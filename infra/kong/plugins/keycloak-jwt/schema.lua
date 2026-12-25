local typedefs = require "kong.db.schema.typedefs"

return {
  name = "keycloak-jwt",
  fields = {
    { protocols = typedefs.protocols_http },
    { config = {
        type = "record",
        fields = {
          -- « referenceable » : la valeur peut venir d'une variable d'environnement, {vault://env/...}
          { emetteur = { type = "string", required = true, referenceable = true } },
          { cles_url = typedefs.url({ required = true }) },
          { clients = { type = "array", required = true, elements = { type = "string" } } },
          { roles = { type = "array", required = true, elements = { type = "string" } } },
          { secret_passerelle = { type = "string", required = true, referenceable = true, encrypted = true } },
          { duree_cache = { type = "integer", default = 300, gt = 0 } },
        },
    } },
  },
}
