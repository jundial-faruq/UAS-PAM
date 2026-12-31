const r = require('express').Router();
const bcrypt = require('bcryptjs'), jwt = require('jsonwebtoken'), crypto = require('crypto');
const { db, fail, wajib, sandiValid, auth } = require('../util');
const hash = t => crypto.createHash('sha256').update(t).digest('hex');
const akses = u => jwt.sign({ id: u.id_pengguna }, process.env.JWT_SECRET, { expiresIn: '15m' });

r.post('/register', async (req, res) => {
  const { nama, username, password } = req.body;
  wajib(nama && username, 'Nama dan username wajib diisi');
  wajib(sandiValid(password), 'Kata sandi minimal 8 karakter, huruf dan angka');
  const [[ada]] = await db.query("SELECT 1 FROM pengguna WHERE peran='pemilik' LIMIT 1");
  if (ada) fail(403, 'Pemilik sudah terdaftar');
  await db.query("INSERT INTO pengguna (nama,nama_pengguna_email,sandi_hash,peran) VALUES (?,?,?,'pemilik')",
    [nama, username, await bcrypt.hash(password, 10)]);
  res.status(201).json({ pesan: 'Registrasi berhasil' });
});
r.post('/login', async (req, res) => {
  const { username, password } = req.body;
  wajib(username && password, 'Username dan kata sandi wajib diisi');
  const [[u]] = await db.query('SELECT * FROM pengguna WHERE nama_pengguna_email=?', [username]);
  if (!u || u.status_akun !== 'Aktif' || !await bcrypt.compare(String(password), u.sandi_hash))
    fail(401, 'Username atau kata sandi salah');
  const penyegar = jwt.sign({ id: u.id_pengguna }, process.env.JWT_SECRET + 'r', { expiresIn: '7d' });
  await db.query('UPDATE pengguna SET token_penyegar_hash=? WHERE id_pengguna=?', [hash(penyegar), u.id_pengguna]);
  res.json({ token_akses: akses(u), token_penyegar: penyegar, peran: u.peran, nama: u.nama });
});
r.post('/refresh', async (req, res) => {
  const t = String(req.body.token_penyegar || '');
  try { jwt.verify(t, process.env.JWT_SECRET + 'r'); } catch { fail(401, 'Sesi berakhir'); }
  const [[u]] = await db.query("SELECT * FROM pengguna WHERE token_penyegar_hash=? AND status_akun='Aktif'", [hash(t)]);
  if (!u) fail(401, 'Sesi berakhir');
  res.json({ token_akses: akses(u) });
});
r.post('/logout', auth, async (req, res) => {
  await db.query('UPDATE pengguna SET token_penyegar_hash=NULL WHERE id_pengguna=?', [req.user.id]);
  res.json({ pesan: 'Berhasil keluar' });
});
module.exports = r;
