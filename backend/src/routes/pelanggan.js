const r = require('express').Router();
const { db, fail, wajib, teleponValid, pemilik } = require('../util');
const isi = b => {
  wajib(String(b.nama || '').trim(), 'Nama wajib diisi');
  wajib(teleponValid(b.no_telepon), 'Nomor telepon tidak valid');
  return [b.nama.trim(), b.no_telepon || null, b.alamat || null, b.keterangan || null];
};
r.get('/', async (req, res) => {
  const q = `%${req.query.q || ''}%`;
  const [rows] = await db.query('SELECT * FROM pelanggan WHERE nama LIKE ? OR no_telepon LIKE ? ORDER BY id_pelanggan DESC', [q, q]);
  res.json(rows);
});
r.get('/:id', async (req, res) => {
  const [[p]] = await db.query('SELECT * FROM pelanggan WHERE id_pelanggan=?', [req.params.id]);
  if (!p) fail(404, 'Pelanggan tidak ditemukan');
  const [kasbon] = await db.query('SELECT * FROM v_kasbon WHERE id_pelanggan=? ORDER BY id_kasbon DESC', [req.params.id]);
  res.json({ ...p, total_piutang: kasbon.reduce((n, k) => n + k.sisa, 0), kasbon });
});
r.post('/', pemilik, async (req, res) => {
  const [h] = await db.query('INSERT INTO pelanggan (nama,no_telepon,alamat,keterangan) VALUES (?,?,?,?)', isi(req.body));
  res.status(201).json({ id_pelanggan: h.insertId });
});
r.put('/:id', pemilik, async (req, res) => {
  const [h] = await db.query('UPDATE pelanggan SET nama=?,no_telepon=?,alamat=?,keterangan=? WHERE id_pelanggan=?', [...isi(req.body), req.params.id]);
  if (!h.affectedRows) fail(404, 'Pelanggan tidak ditemukan');
  res.json({ pesan: 'Tersimpan' });
});
r.delete('/:id', pemilik, async (req, res) => {
  const [h] = await db.query('DELETE FROM pelanggan WHERE id_pelanggan=?', [req.params.id]);
  if (!h.affectedRows) fail(404, 'Pelanggan tidak ditemukan');
  res.json({ pesan: 'Terhapus' });
});
module.exports = r;
