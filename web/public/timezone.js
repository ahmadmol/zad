import { load } from './state.js';

const columns = 48;
const rows = 24;
const cellBytes = 2;
const rootEnd = columns * rows * cellBytes;
const leafLimit = 3136;

export async function resolveTimeZone(latitude, longitude) {
  if (![latitude, longitude].every(Number.isFinite) || Math.abs(latitude) > 90 || Math.abs(longitude) > 180) return null;
  if (latitude === 90) return 'Etc/GMT';
  const { grid, zones } = await load('timezone_grid');
  const firstLeaf = leafLimit - zones.length;
  let x = columns * (180 + longitude) / 360.00000000000006;
  let y = rows * (90 - latitude) / 180.00000000000003;
  let column = Math.floor(x);
  let row = Math.floor(y);
  let offset = cellBytes * (row * columns + column);
  let node = -1;
  // Each internal cell is subdivided into four quadrants, and a leaf indexes the zone list.
  while (offset >= 0 && offset < grid.length - 1) {
    const value = 56 * (grid.charCodeAt(offset) - 35) + (grid.charCodeAt(offset + 1) - 35);
    if (value >= firstLeaf) return zones[value - firstLeaf] || null;
    node += value + 1;
    x = 2 * (x - column);
    y = 2 * (y - row);
    column = Math.floor(x);
    row = Math.floor(y);
    offset = rootEnd + cellBytes * (4 * node + 2 * row + column);
  }
  return null;
}

