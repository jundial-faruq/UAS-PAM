const r = require('express').Router();
const { db, fail, wajib, hariIni, tanggalValid, pemilik, transaksi } = require('../util');
function isi(b) {
  const tgl = b.tanggal_kasbon || hariIni(), tempo = b.tanggal_jatuh_tempo, jumlah = b.jumlah_kasbon;
  wajib(Number.isInteger(b.id_pelanggan), 'Pelanggan wajib dipilih');
  wajib(Number.isSafeInteger(jumlah) && jumlah > 0, 'Jumlah harus lebih dari 0');
  wajib(tanggalValid(tgl) && tanggalValid(tempo) && tempo >= tgl, 'Tanggal tidak valid');
  return [b.id_pelanggan, tgl, tempo, jumlah, b.keterangan || null, b.foto_bukti || null];
}
r.get('/', async (req, res) => {
  const { q = '', status, tanggal } = req.query;
  let sql = 'SELECT * FROM v_kasbon WHERE nama_pelanggan LIKE ?'; const p = [`%${q}%`];
  if (status) { sql += ' AND status=?'; p.push(status); }
  if (tanggal) { sql += ' AND tanggal_kasbon=?'; p.push(tanggal); }
  const [rows] = await db.query(sql + ' ORDER BY id_kasbon DESC', p);
  res.json(rows);
});
r.get('/:id', async (req, res) => {
  const [[k]] = await db.query('SELECT * FROM v_kasbon WHERE id_kasbon=?', [req.params.id]);
  if (!k) fail(404, 'Kasbon tidak ditemukan');
  const [pembayaran] = await db.query('SELECT * FROM pembayaran WHERE id_kasbon=? ORDER BY id_pembayaran DESC', [req.params.id]);
  res.json({ ...k, pembayaran });
});
r.post('/', async (req, res) => {
  const [h] = await db.query('INSERT INTO kasbon (id_pelanggan,tanggal_kasbon,tanggal_jatuh_tempo,jumlah_kasbon,keterangan,foto_bukti,id_pengguna) VALUES (?,?,?,?,?,?,?)', [...isi(req.body), req.user.id]);
  res.status(201).json({ id_kasbon: h.insertId });
});
r.put('/:id', pemilik, async (req, res) => {
  const data = isi(req.body);
  await transaksi(async c => {
    const [[k]] = await c.query('SELECT 1 FROM kasbon WHERE id_kasbon=? FOR UPDATE', [req.params.id]);
    if (!k) fail(404, 'Kasbon tidak ditemukan');
    const [[b]] = await c.query('SELECT COALESCE(SUM(jumlah_pembayaran),0) AS total FROM pembayaran WHERE id_kasbon=? FOR UPDATE', [req.params.id]);
    wajib(data[3] >= b.total, 'Jumlah lebih kecil dari total pembayaran');
    await c.query('UPDATE kasbon SET id_pelanggan=?,tanggal_kasbon=?,tanggal_jatuh_tempo=?,jumlah_kasbon=?,keterangan=?,foto_bukti=? WHERE id_kasbon=?', [...data, req.params.id]);
  });
  res.json({ pesan: 'Tersimpan' });
});
r.delete('/:id', pemilik, async (req, res) => {
  const [h] = await db.query('DELETE FROM kasbon WHERE id_kasbon=?', [req.params.id]);
  if (!h.affectedRows) fail(404, 'Kasbon tidak ditemukan');
  res.json({ pesan: 'Terhapus' });
});
module.exports = r;
