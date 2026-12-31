const r = require('express').Router();
const bcrypt = require('bcryptjs');
const { db, fail, wajib, teleponValid, sandiValid } = require('../util');
const kolom = 'id_pengguna, nama, nama_pengguna_email, no_telepon, status_akun';

function isi(b) {
  const nama = String(b.nama || '').trim(), username = String(b.username || '').trim();
  wajib(nama && username, 'Nama dan username wajib diisi');
  wajib(teleponValid(b.no_telepon), 'Nomor telepon tidak valid');
  wajib(!b.password || sandiValid(b.password), 'Kata sandi minimal 8 karakter, huruf dan angka');
  const status = b.status_akun || 'Aktif';
  wajib(['Aktif', 'Nonaktif'].includes(status), 'Status harus Aktif atau Nonaktif');
  return [nama, username, b.no_telepon || null, status];
}
r.get('/', async (req, res) => {
  const q = `%${req.query.q || ''}%`;
  const [rows] = await db.query(`SELECT ${kolom} FROM pengguna WHERE peran='staf' AND (nama LIKE ? OR nama_pengguna_email LIKE ?) ORDER BY id_pengguna DESC`, [q, q]);
  res.json(rows);
});
r.post('/', async (req, res) => {
  const data = isi(req.body);
  wajib(req.body.password, 'Kata sandi wajib diisi');
  const [h] = await db.query("INSERT INTO pengguna (nama,nama_pengguna_email,no_telepon,status_akun,sandi_hash,peran) VALUES (?,?,?,?,?,'staf')",
    [...data, await bcrypt.hash(req.body.password, 10)]);
  res.status(201).json({ id_pengguna: h.insertId });
});
r.put('/:id', async (req, res) => {
  const data = isi(req.body);
  const sandi = req.body.password ? await bcrypt.hash(req.body.password, 10) : null;
  const [h] = await db.query("UPDATE pengguna SET nama=?,nama_pengguna_email=?,no_telepon=?,status_akun=?,sandi_hash=COALESCE(?,sandi_hash) WHERE id_pengguna=? AND peran='staf'",
    [...data, sandi, req.params.id]);
  if (!h.affectedRows) fail(404, 'Staf tidak ditemukan');
  if (sandi || data[3] === 'Nonaktif')
    await db.query('UPDATE pengguna SET token_penyegar_hash=NULL WHERE id_pengguna=?', [req.params.id]);
  res.json({ pesan: 'Tersimpan' });
});
r.delete('/:id', async (req, res) => {
  try {
    const [h] = await db.query("DELETE FROM pengguna WHERE id_pengguna=? AND peran='staf'", [req.params.id]);
    if (!h.affectedRows) fail(404, 'Staf tidak ditemukan');
  } catch (e) {
    if (e.code !== 'ER_ROW_IS_REFERENCED_2') throw e;
    await db.query("UPDATE pengguna SET status_akun='Nonaktif', token_penyegar_hash=NULL WHERE id_pengguna=?", [req.params.id]);
  }
  res.json({ pesan: 'Selesai' });
});
module.exports = r;
