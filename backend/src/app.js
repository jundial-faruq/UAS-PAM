const express = require('express');
const app = express();
app.use(express.json());
app.use((req, res, next) => { req.body ??= {}; next(); });
app.use('/auth', require('./routes/auth'));
app.use('/pelanggan', require('./util').auth, require('./routes/pelanggan'));
app.use('/kasbon', require('./util').auth, require('./routes/kasbon'));
app.use('/pembayaran', require('./util').auth, require('./routes/pembayaran'));
const { auth, pemilik } = require('./util');
app.use('/staf', auth, pemilik, require('./routes/staf'));
app.use((err, req, res, next) => {
  let status = err.status || 500, pesan = err.message;
  if (err.code === 'ER_ROW_IS_REFERENCED_2') { status = 409; pesan = 'Data masih dipakai transaksi'; }
  if (err.code === 'ER_DUP_ENTRY') { status = 409; pesan = 'Data sudah ada'; }
  if (status === 500) { console.error(err); pesan = 'Kesalahan server'; }
  res.status(status).json({ pesan });
});
app.listen(process.env.PORT || 3000, () => console.log('API BonWarung berjalan'));
