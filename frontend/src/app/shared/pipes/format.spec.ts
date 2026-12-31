import { EurosPipe, JourPipe } from './format';

describe('Formats', () => {
  it('formate montants et dates en français, sans décalage de jour', () => {
    expect(new EurosPipe().transform(1234.5).replace(/\s/g, ' ')).toBe('1 234,50 €');
    expect(new JourPipe().transform('2026-01-01')).toContain('1 janv. 2026');
    expect(new EurosPipe().transform(null)).toBe('–');
  });
});
