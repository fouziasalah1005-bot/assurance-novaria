import { effacerJetons, garderJetons, lireJetons } from './jetons.storage';

describe('Jetons gardés dans le sessionStorage', () => {
  beforeEach(() => sessionStorage.clear());

  it('sont relus après un rechargement de la page', () => {
    garderJetons({ token: 'acces', refreshToken: 'renouvellement', idToken: 'identite' });
    expect(lireJetons()).toEqual({ token: 'acces', refreshToken: 'renouvellement', idToken: 'identite' });
  });

  it('sont effacés à la déconnexion', () => {
    garderJetons({ token: 'acces', refreshToken: 'renouvellement' });
    effacerJetons();
    expect(lireJetons()).toBeNull();
  });

  it('sont ignorés quand ils sont incomplets ou illisibles', () => {
    garderJetons({ token: 'acces' });
    expect(lireJetons()).toBeNull();
    sessionStorage.setItem('indemnia.jetons', '{abîmé');
    expect(lireJetons()).toBeNull();
  });
});
