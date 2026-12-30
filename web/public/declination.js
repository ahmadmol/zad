// Magnetic declination from the World Magnetic Model 2020 (NOAA/NCEI and BGS, public domain).
// The coefficients are the ones Android's GeomagneticField uses, so the site and the app agree.
// Each row is [g, h, yearly change of g, yearly change of h] for degree n and order m <= n.
const terms = [
  [-29404.5, 0, 6.7, 0], [-1450.7, 4652.9, 7.7, -25.1], [-2500, 0, -11.5, 0], [2982, -2991.6, -7.1, -30.2],
  [1676.8, -734.8, -2.2, -23.9], [1363.9, 0, 2.8, 0], [-2381, -82.2, -6.2, 5.7], [1236.2, 241.8, 3.4, -1],
  [525.7, -542.9, -12.2, 1.1], [903.1, 0, -1.1, 0], [809.4, 282, -1.6, 0.2], [86.2, -158.4, -6, 6.9],
  [-309.4, 199.8, 5.4, 3.7], [47.9, -350.1, -5.5, -5.6], [-234.4, 0, -0.3, 0], [363.1, 47.7, 0.6, 0.1],
  [187.8, 208.4, -0.7, 2.5], [-140.7, -121.3, 0.1, -0.9], [-151.2, 32.2, 1.2, 3], [13.7, 99.1, 1, 0.5],
  [65.9, 0, -0.6, 0], [65.6, -19.1, -0.4, 0.1], [73, 25, 0.5, -1.8], [-121.5, 52.7, 1.4, -1.4],
  [-36.2, -64.4, -1.4, 0.9], [13.5, 9, 0, 0.1], [-64.7, 68.1, 0.8, 1], [80.6, 0, -0.1, 0], [-76.8, -51.4, -0.3, 0.5],
  [-8.3, -16.8, -0.1, 0.6], [56.5, 2.3, 0.7, -0.7], [15.8, 23.5, 0.2, -0.2], [6.4, -2.2, -0.5, -1.2],
  [-7.2, -27.2, -0.8, 0.2], [9.8, -1.9, 1, 0.3], [23.6, 0, -0.1, 0], [9.8, 8.4, 0.1, -0.3],
  [-17.5, -15.3, -0.1, 0.7], [-0.4, 12.8, 0.5, -0.2], [-21.1, -11.8, -0.1, 0.5], [15.3, 14.9, 0.4, -0.3],
  [13.7, 3.6, 0.5, -0.5], [-16.5, -6.9, 0, 0.4], [-0.3, 2.8, 0.4, 0.1], [5, 0, -0.1, 0], [8.2, -23.3, -0.2, -0.3],
  [2.9, 11.1, 0, 0.2], [-1.4, 9.8, 0.4, -0.4], [-1.1, -5.1, -0.3, 0.4], [-13.3, -6.2, 0, 0.1], [1.1, 7.8, 0.3, 0],
  [8.9, 0.4, 0, -0.2], [-9.3, -1.5, 0, 0.5], [-11.9, 9.7, -0.4, 0.2], [-1.9, 0, 0, 0], [-6.2, 3.4, 0, 0],
  [-0.1, -0.2, 0, 0.1], [1.7, 3.5, 0.2, -0.3], [-0.9, 4.8, -0.1, 0.1], [0.6, -8.6, -0.2, -0.2], [-0.9, -0.1, 0, 0.1],
  [1.9, -4.2, -0.1, 0], [1.4, -3.4, -0.2, -0.1], [-2.4, -0.1, -0.1, 0.2], [-3.9, -8.8, 0, 0], [3, 0, 0, 0],
  [-1.4, 0, -0.1, 0], [-2.5, 2.6, 0, 0.1], [2.4, -0.5, 0, 0], [-0.9, -0.4, 0, 0.2], [0.3, 0.6, -0.1, 0],
  [-0.7, -0.2, 0, 0], [-0.1, -1.7, 0, 0.1], [1.4, -1.6, -0.1, 0], [-0.6, -3, -0.1, -0.1], [0.2, -2, -0.1, 0],
  [3.1, -2.6, -0.1, 0], [-2, 0, 0, 0], [-0.1, -1.2, 0, 0], [0.5, 0.5, 0, 0], [1.3, 1.3, 0, -0.1],
  [-1.2, -1.8, 0, 0.1], [0.7, 0.1, 0, 0], [0.3, 0.7, 0, 0], [0.5, -0.1, 0, 0], [-0.2, 0.6, 0, 0.1],
  [-0.5, 0.2, 0, 0], [0.1, -0.9, 0, 0], [-1.1, 0, 0, 0], [-0.3, 0.5, -0.1, -0.1],
];
const degrees = 12;
const radians = Math.PI / 180;
const epoch = Date.UTC(2020, 0, 1);

/** Degrees to add to a compass (magnetic) heading to get a heading from true north. */
export function declination(latitude, longitude, time = Date.now()) {
  const years = (time - epoch) / 31536000000;
  const lat = Math.max(-89.99, Math.min(89.99, latitude)) * radians;
  const lon = longitude * radians;
  // Geodetic to geocentric latitude and radius at sea level on WGS84.
  const a2 = 6378.137 ** 2;
  const b2 = 6356.7523 ** 2;
  const [sin, cos] = [Math.sin(lat), Math.cos(lat)];
  const root = Math.sqrt(a2 * cos * cos + b2 * sin * sin);
  const geocentric = Math.atan2(b2 * sin, a2 * cos);
  const radius = Math.sqrt((a2 * a2 * cos * cos + b2 * b2 * sin * sin)) / root;
  const ct = Math.sin(geocentric);
  const st = Math.cos(geocentric);

  // Schmidt semi-normalised associated Legendre functions and their derivatives by colatitude.
  const p = [[1]];
  const dp = [[0]];
  let [north, east, down] = [0, 0, 0];
  let index = 0;
  for (let n = 1; n <= degrees; n++) {
    p[n] = [];
    dp[n] = [];
    const ratio = (6371.2 / radius) ** (n + 2);
    for (let m = 0; m <= n; m++) {
      if (m === n) {
        const k = n === 1 ? 1 : Math.sqrt((2 * n - 1) / (2 * n));
        p[n][m] = k * st * p[n - 1][m - 1];
        dp[n][m] = k * (st * dp[n - 1][m - 1] + ct * p[n - 1][m - 1]);
      } else {
        const k = Math.sqrt(n * n - m * m);
        const j = n - 2 >= m ? Math.sqrt((n - 1) ** 2 - m * m) : 0;
        p[n][m] = ((2 * n - 1) * ct * p[n - 1][m] - (j && j * p[n - 2][m])) / k;
        dp[n][m] = ((2 * n - 1) * (ct * dp[n - 1][m] - st * p[n - 1][m]) - (j && j * dp[n - 2][m])) / k;
      }
      const [g0, h0, dg, dh] = terms[index++];
      const [g, h] = [g0 + years * dg, h0 + years * dh];
      const [cm, sm] = [Math.cos(m * lon), Math.sin(m * lon)];
      north += ratio * (g * cm + h * sm) * dp[n][m];
      east += ratio * m * (g * sm - h * cm) * p[n][m] / st;
      down -= ratio * (n + 1) * (g * cm + h * sm) * p[n][m];
    }
  }
  const tilt = lat - geocentric;
  return Math.atan2(east, north * Math.cos(tilt) + down * Math.sin(tilt)) / radians;
}
