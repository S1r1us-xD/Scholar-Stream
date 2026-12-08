// The backend returns paper.category as a nested object ({ id, name })
// or null — never as a plain string. Render it as text safely.
export const categoryLabel = (c) => {
  if (c && typeof c === 'object') return c.name || 'GENERAL';
  return c || 'GENERAL';
};

export default categoryLabel;
