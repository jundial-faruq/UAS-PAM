CREATE DATABASE IF NOT EXISTS bonwarung_uas;
USE bonwarung_uas;
CREATE TABLE pengguna (
  id_pengguna INT AUTO_INCREMENT PRIMARY KEY,
  nama VARCHAR(100) NOT NULL,
  nama_pengguna_email VARCHAR(100) NOT NULL UNIQUE,
  sandi_hash VARCHAR(100) NOT NULL,
  no_telepon VARCHAR(20),
  peran ENUM('pemilik','staf') NOT NULL,
  status_akun ENUM('Aktif','Nonaktif') NOT NULL DEFAULT 'Aktif',
  token_penyegar_hash CHAR(64),
  dibuat_pada TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE pelanggan (
  id_pelanggan INT AUTO_INCREMENT PRIMARY KEY,
  nama VARCHAR(100) NOT NULL,
  no_telepon VARCHAR(20), alamat VARCHAR(255), keterangan VARCHAR(255),
  dibuat_pada TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE kasbon (
  id_kasbon INT AUTO_INCREMENT PRIMARY KEY,
  id_pelanggan INT NOT NULL, id_pengguna INT NOT NULL,
  tanggal_kasbon DATE NOT NULL, tanggal_jatuh_tempo DATE NOT NULL,
  jumlah_kasbon BIGINT NOT NULL CHECK (jumlah_kasbon > 0),
  keterangan VARCHAR(255), foto_bukti VARCHAR(255),
  FOREIGN KEY (id_pelanggan) REFERENCES pelanggan(id_pelanggan),
  FOREIGN KEY (id_pengguna) REFERENCES pengguna(id_pengguna)
);
CREATE TABLE pembayaran (
  id_pembayaran INT AUTO_INCREMENT PRIMARY KEY,
  id_kasbon INT NOT NULL, id_pengguna INT NOT NULL,
  tanggal_pembayaran DATE NOT NULL,
  jumlah_pembayaran BIGINT NOT NULL CHECK (jumlah_pembayaran > 0),
  keterangan VARCHAR(255), foto_bukti VARCHAR(255),
  FOREIGN KEY (id_kasbon) REFERENCES kasbon(id_kasbon),
  FOREIGN KEY (id_pengguna) REFERENCES pengguna(id_pengguna)
);
CREATE VIEW v_kasbon AS
SELECT k.*, p.nama AS nama_pelanggan,
  COALESCE(SUM(b.jumlah_pembayaran),0) AS total_bayar,
  k.jumlah_kasbon - COALESCE(SUM(b.jumlah_pembayaran),0) AS sisa,
  CASE WHEN COUNT(b.id_pembayaran)=0 THEN 'Belum Lunas'
       WHEN SUM(b.jumlah_pembayaran)<k.jumlah_kasbon THEN 'Cicilan' ELSE 'Lunas' END AS status,
  (k.jumlah_kasbon > COALESCE(SUM(b.jumlah_pembayaran),0)
   AND k.tanggal_jatuh_tempo < DATE(UTC_TIMESTAMP() + INTERVAL 7 HOUR)) AS terlambat
FROM kasbon k JOIN pelanggan p USING (id_pelanggan)
LEFT JOIN pembayaran b ON b.id_kasbon=k.id_kasbon
GROUP BY k.id_kasbon;
