-- Vérifie le jeton Keycloak, puis transmet l'identité au service par des en-têtes.
-- Les clés publiques sont lues chez Keycloak : une rotation de clés ne demande aucun réglage.
local cjson = require "cjson.safe"
local http = require "resty.http"
local pkey = require "resty.openssl.pkey"
local jwt_parser = require "kong.plugins.jwt.jwt_parser"

local TOLERANCE = 30       -- secondes d'écart d'horloge acceptées
local DELAI_RELECTURE = 10 -- au plus une relecture des clés toutes les 10 s sur clé inconnue
local EN_TETES = { "X-User-Id", "X-User-Role", "X-User-Name", "X-User-Email", "X-Gateway-Secret" }

local derniere_relecture = {}

local KeycloakJwt = {
  PRIORITY = 1450, -- après CORS (2000), avant le rate limiting (910)
  VERSION = "1.0.0",
}

local function refuser(statut, code, detail)
  local corps = cjson.encode({ status = statut, title = statut == 401 and "Unauthorized" or "Service Unavailable",
                               code = code, detail = detail })
  local en_tetes = { ["Content-Type"] = "application/problem+json" }
  if statut == 401 then
    en_tetes["WWW-Authenticate"] = 'Bearer error="invalid_token"'
  end
  return kong.response.exit(statut, corps, en_tetes)
end

-- Clés de signature du realm, au format PEM et indexées par identifiant (kid)
local function charger_cles(url)
  local client = http.new()
  client:set_timeout(3000)
  local reponse, erreur = client:request_uri(url)
  if not reponse or reponse.status ~= 200 then
    return nil, "clés Keycloak illisibles : " .. (erreur or reponse.status)
  end
  local jwks = cjson.decode(reponse.body)
  if not jwks or type(jwks.keys) ~= "table" then
    return nil, "réponse inattendue de Keycloak"
  end
  local cles = {}
  for _, jwk in ipairs(jwks.keys) do
    if jwk.kty == "RSA" and jwk.use == "sig" and jwk.kid then
      local cle, err = pkey.new(cjson.encode(jwk), { format = "JWK" })
      if cle then
        cles[jwk.kid] = cle:to_PEM("public")
      else
        kong.log.warn("clé ignorée ", jwk.kid, " : ", err)
      end
    end
  end
  return cles
end

local function trouver_cle(conf, kid)
  local cache = "keycloak-jwt:" .. conf.cles_url
  local options = { ttl = conf.duree_cache, resurrect_ttl = 60 }
  local cles, erreur = kong.cache:get(cache, options, charger_cles, conf.cles_url)
  if erreur or not cles then
    return nil, erreur or "aucune clé"
  end
  local maintenant = ngx.now()
  if not cles[kid] and maintenant - (derniere_relecture[cache] or 0) > DELAI_RELECTURE then
    -- Clé inconnue : Keycloak vient peut-être d'en changer
    derniere_relecture[cache] = maintenant
    kong.cache:invalidate_local(cache)
    cles, erreur = kong.cache:get(cache, options, charger_cles, conf.cles_url)
    if erreur or not cles then
      return nil, erreur or "aucune clé"
    end
  end
  return cles[kid]
end

local function contient(liste, valeur)
  for _, v in ipairs(liste) do
    if v == valeur then
      return true
    end
  end
  return false
end

-- Texte UTF-8 transporté sans risque dans un en-tête HTTP
local function encoder(valeur)
  return type(valeur) == "string" and ngx.escape_uri(valeur) or ""
end

function KeycloakJwt:access(conf)
  -- Un client ne doit jamais pouvoir fournir lui-même son identité
  for _, nom in ipairs(EN_TETES) do
    kong.service.request.clear_header(nom)
  end

  local autorisation = kong.request.get_header("Authorization")
  local brut = autorisation and autorisation:match("^[Bb][Ee][Aa][Rr][Ee][Rr]%s+(%S+)$")
  if not brut then
    return refuser(401, "JETON_ABSENT", "Connectez-vous pour continuer.")
  end

  local jeton = jwt_parser:new(brut)
  -- L'algorithme est imposé : ni « none », ni HS256 signé avec la clé publique
  if not jeton or jeton.header.alg ~= "RS256" or type(jeton.header.kid) ~= "string" then
    return refuser(401, "JETON_INVALIDE", "Votre session n'est pas valide. Reconnectez-vous.")
  end

  local cle, erreur = trouver_cle(conf, jeton.header.kid)
  if erreur then
    kong.log.err(erreur)
    return refuser(503, "AUTHENTIFICATION_INDISPONIBLE", "La connexion est momentanément indisponible.")
  end

  local c = jeton.claims
  local valide = cle and jeton:verify_signature(cle)
    and c.iss == conf.emetteur
    and c.typ == "Bearer"
    and contient(conf.clients, c.azp)
    and type(c.sub) == "string" and c.sub ~= ""
    and (c.nbf == nil or (type(c.nbf) == "number" and c.nbf <= ngx.time() + TOLERANCE))
  if not valide then
    return refuser(401, "JETON_INVALIDE", "Votre session n'est pas valide. Reconnectez-vous.")
  end
  if type(c.exp) ~= "number" or c.exp + TOLERANCE <= ngx.time() then
    return refuser(401, "JETON_EXPIRE", "Votre session a expiré. Reconnectez-vous.")
  end

  local roles = {}
  local acces = type(c.realm_access) == "table" and c.realm_access.roles
  for _, role in ipairs(type(acces) == "table" and acces or {}) do
    if contient(conf.roles, role) then
      roles[#roles + 1] = role
    end
  end

  kong.service.request.set_headers({
    ["X-User-Id"] = c.sub,
    ["X-User-Role"] = table.concat(roles, ","),
    ["X-User-Name"] = encoder(c.name or c.preferred_username),
    ["X-User-Email"] = encoder(c.email),
    ["X-Gateway-Secret"] = conf.secret_passerelle,
  })
  -- Le service n'a plus besoin du jeton
  kong.service.request.clear_header("Authorization")
  -- Le rate limiting compte ainsi par utilisateur, et non par adresse
  kong.client.authenticate(nil, { id = c.sub })
end

return KeycloakJwt
