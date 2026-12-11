CREATE DATABASE db_minimarket;
USE db_minimarket;

-- Tabel Barang
CREATE TABLE barang (
    id_barang VARCHAR(10) PRIMARY KEY,
    nama_barang VARCHAR(100),
    harga DECIMAL(10,2),
    stok INT
);

-- Tabel Transaksi
CREATE TABLE transaksi (
    id_transaksi INT AUTO_INCREMENT PRIMARY KEY,
    kode_transaksi VARCHAR(10) UNIQUE,
    tanggal DATETIME DEFAULT CURRENT_TIMESTAMP,
    total DECIMAL(10,2),
    diskon DECIMAL(10,2),
    total_bayar DECIMAL(10,2),
    metode_pembayaran VARCHAR(20),
    status_member VARCHAR(10)
);

-- Tabel Detail Transaksi
CREATE TABLE detail_transaksi (
    id_detail INT AUTO_INCREMENT PRIMARY KEY,
    id_transaksi INT,
    id_barang VARCHAR(10),
    jumlah INT,
    harga DECIMAL(10,2),
    subtotal DECIMAL(10,2),
    FOREIGN KEY (id_transaksi) REFERENCES transaksi(id_transaksi),
    FOREIGN KEY (id_barang) REFERENCES barang(id_barang)
);
