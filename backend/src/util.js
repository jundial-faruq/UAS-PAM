const mysql = require('mysql2/promise');
const jwt = require('jsonwebtoken');
const db = mysql.createPool({ host: process.env.DB_HOST, user: process.env.DB_USER,
  password: process.env.DB_PASSWORD, database: process.env.DB_NAME,
  dateStrings: true, decimalNumbers: true });

const fail = (status, pesan) => { throw Object.assign(new Error(pesan), { status }); };
const wajib = (ok, pesan) => ok || fail(400, pesan);
const hariIni = () => new Date(Date.now() + 7 * 3600e3).toISOString().slice(0, 10);
const tanggalValid = t => /^\d{4}-\d{2}-\d{2}$/.test(t) && !isNaN(Date.parse(t))
  && new Date(t).toISOString().startsWith(t);
const teleponValid = t => !t || /^\d{8,15}$/.test(t);
const sandiValid = s => typeof s === 'string' && /^(?=.*[A-Za-z])(?=.*\d).{8,}$/.test(s);

async function auth(req, res, next) {
  let data;
  try { data = jwt.verify((req.headers.authorization || '').slice(7), process.env.JWT_SECRET); }
  catch { fail(401, 'Token tidak valid'); }
  const [[u]] = await db.query('SELECT id_pengguna AS id, peran, status_akun FROM pengguna WHERE id_pengguna=?', [data.id]);
  if (!u || u.status_akun !== 'Aktif') fail(401, 'Akun tidak aktif');
  req.user = u; next();
}
const pemilik = (req, res, next) => req.user.peran === 'pemilik' ? next() : fail(403, 'Khusus pemilik');

async function transaksi(kerja) {
  const c = await db.getConnection();
  try { await c.beginTransaction(); const hasil = await kerja(c); await c.commit(); return hasil; }
  catch (e) { await c.rollback(); throw e; }
  finally { c.release(); }
}
module.exports = { db, fail, wajib, hariIni, tanggalValid, teleponValid, sandiValid, auth, pemilik, transaksi };
