const r = require('express').Router();
const { db, fail, wajib, hariIni, tanggalValid, pemilik, transaksi } = require('../util');
const dasar = `SELECT b.*, p.nama AS nama_pelanggan, u.nama AS pencatat FROM pembayaran b
  JOIN kasbon k USING (id_kasbon) JOIN pelanggan p USING (id_pelanggan)
  JOIN pengguna u ON u.id_pengguna=b.id_pengguna`;
async function cek(c, idKasbon, body, kecuali = 0) {
  const tgl = body.tanggal_pembayaran || hariIni(), jumlah = body.jumlah_pembayaran;
  wajib(tanggalValid(tgl), 'Tanggal tidak valid');
  wajib(Number.isSafeInteger(jumlah) && jumlah > 0, 'Jumlah harus lebih dari 0');
  const [[k]] = await c.query('SELECT jumlah_kasbon FROM kasbon WHERE id_kasbon=? FOR UPDATE', [idKasbon]);
  if (!k) fail(404, 'Kasbon tidak ditemukan');
  const [[b]] = await c.query('SELECT COALESCE(SUM(jumlah_pembayaran),0) AS total FROM pembayaran WHERE id_kasbon=? AND id_pembayaran<>? FOR UPDATE', [idKasbon, kecuali]);
  wajib(jumlah <= k.jumlah_kasbon - b.total, 'Jumlah melebihi sisa piutang');
  return [tgl, jumlah, body.keterangan || null, body.foto_bukti || null];
}
r.get('/', async (req, res) => {
  const { q = '', tanggal, id_kasbon } = req.query;
  let sql = dasar + ' WHERE p.nama LIKE ?'; const v = [`%${q}%`];
  if (tanggal) { sql += ' AND b.tanggal_pembayaran=?'; v.push(tanggal); }
  if (id_kasbon) { sql += ' AND b.id_kasbon=?'; v.push(id_kasbon); }
  const [rows] = await db.query(sql + ' ORDER BY b.id_pembayaran DESC', v);
  res.json(rows);
});
r.get('/:id', async (req, res) => {
  const [[b]] = await db.query(dasar + ' WHERE b.id_pembayaran=?', [req.params.id]);
  if (!b) fail(404, 'Pembayaran tidak ditemukan');
  res.json(b);
});
r.post('/', async (req, res) => {
  const id = await transaksi(async c => {
    const data = await cek(c, req.body.id_kasbon ?? 0, req.body);
    const [h] = await c.query('INSERT INTO pembayaran (tanggal_pembayaran,jumlah_pembayaran,keterangan,foto_bukti,id_kasbon,id_pengguna) VALUES (?,?,?,?,?,?)', [...data, req.body.id_kasbon, req.user.id]);
    return h.insertId;
  });
  res.status(201).json({ id_pembayaran: id });
});
r.put('/:id', pemilik, async (req, res) => {
  await transaksi(async c => {
    const [[lama]] = await c.query('SELECT id_kasbon FROM pembayaran WHERE id_pembayaran=?', [req.params.id]);
    if (!lama) fail(404, 'Pembayaran tidak ditemukan');
    const data = await cek(c, lama.id_kasbon, req.body, req.params.id);
    await c.query('UPDATE pembayaran SET tanggal_pembayaran=?,jumlah_pembayaran=?,keterangan=?,foto_bukti=? WHERE id_pembayaran=?', [...data, req.params.id]);
  });
  res.json({ pesan: 'Tersimpan' });
});
r.delete('/:id', pemilik, async (req, res) => {
  const [h] = await db.query('DELETE FROM pembayaran WHERE id_pembayaran=?', [req.params.id]);
  if (!h.affectedRows) fail(404, 'Pembayaran tidak ditemukan');
  res.json({ pesan: 'Terhapus' });
});
module.exports = r;
