import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);

        // ===== 1. INPUT DATA BARANG =====
        System.out.println("=== INPUT DATA BARANG ===");
        System.out.print("ID Barang   : ");
        String id = in.nextLine();
        System.out.print("Nama Barang : ");
        String nama = in.nextLine();
        System.out.print("Harga       : ");
        double harga = Double.parseDouble(in.nextLine());
        System.out.print("Stok        : ");
        int stok = Integer.parseInt(in.nextLine());

        Barang barang = new Barang(id, nama, harga, stok);

        try (Connection c = KoneksiDB.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "INSERT INTO barang VALUES (?,?,?,?)")) {
            ps.setString(1, barang.getIdBarang());
            ps.setString(2, barang.getNamaBarang());
            ps.setDouble(3, barang.getHarga());
            ps.setInt(4, barang.getStok());
            ps.executeUpdate();
            System.out.println("Data barang berhasil disimpan!");
        } catch (SQLException e) {
            System.out.println("Gagal simpan: " + e.getMessage());
            return;
        }

        // ===== 2. TRANSAKSI PENJUALAN =====
        System.out.println("\n=== TRANSAKSI PENJUALAN ===");
        System.out.print("Kode Member (kosong jika non-member): ");
        String kodeMember = in.nextLine().trim();
        boolean member = !kodeMember.isEmpty();

        // Polymorphism lewat interface Transaksi
        Transaksi transaksi = member ? new PenjualanMember() : new PenjualanReguler();
        transaksi.prosesTransaksi();

        System.out.print("Pilih Paket Bundling? (Y/T): ");
        boolean bundling = in.nextLine().equalsIgnoreCase("Y");

        double total;
        String item;
        int jumlah = 1;
        if (bundling) {
            System.out.println("Pilih Paket: 1. Hemat Sehat (Aqua + Roti) - Rp 8.000");
            in.nextLine(); // pilihan paket
            total = 8000;
            item = barang.getNamaBarang() + " x " + jumlah;
        } else {
            System.out.print("Jumlah beli: ");
            jumlah = Integer.parseInt(in.nextLine());
            total = barang.getHarga() * jumlah;
            item = barang.getNamaBarang() + " x " + jumlah;
        }

        double diskon = member ? total * 0.10 : 0;
        double totalBayar = total - diskon;

        System.out.print("Metode Bayar (Tunai/QRIS): ");
        String metode = in.nextLine();

        System.out.printf("Total Belanja : Rp %,.0f%n", total);
        System.out.printf("Diskon Member : Rp %,.0f%n", diskon);
        System.out.printf("Total Bayar   : Rp %,.0f%n", totalBayar);
        System.out.println("Metode Bayar  : " + metode);

        // Kurangi stok + simpan ke database
        String kodeTrx = "TRS001";
        try {
            barang.kurangiStok(jumlah);
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
            return;
        }

        try (Connection c = KoneksiDB.getConnection()) {
            // kode transaksi otomatis: TRS + nomor urut
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM transaksi")) {
                if (rs.next()) kodeTrx = String.format("TRS%03d", rs.getInt(1) + 1);
            }

            int idTransaksi;
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO transaksi (kode_transaksi,total,diskon,total_bayar,"
                    + "metode_pembayaran,status_member) VALUES (?,?,?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, kodeTrx);
                ps.setDouble(2, total);
                ps.setDouble(3, diskon);
                ps.setDouble(4, totalBayar);
                ps.setString(5, metode);
                ps.setString(6, member ? "MEMBER" : "REGULER");
                ps.executeUpdate();
                ResultSet keys = ps.getGeneratedKeys();
                keys.next();
                idTransaksi = keys.getInt(1);
            }

            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO detail_transaksi (id_transaksi,id_barang,jumlah,harga,subtotal)"
                    + " VALUES (?,?,?,?,?)")) {
                ps.setInt(1, idTransaksi);
                ps.setString(2, barang.getIdBarang());
                ps.setInt(3, jumlah);
                ps.setDouble(4, barang.getHarga());
                ps.setDouble(5, total);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE barang SET stok=? WHERE id_barang=?")) {
                ps.setInt(1, barang.getStok());
                ps.setString(2, barang.getIdBarang());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            System.out.println("Gagal simpan transaksi: " + e.getMessage());
            return;
        }

        // ===== STRUK =====
        String tgl = new SimpleDateFormat("dd-MM-yyyy HH:mm:ss").format(new Date());
        System.out.println("\n=== STRUK TRANSAKSI ===");
        System.out.println("No. Transaksi : " + kodeTrx);
        System.out.println("Tanggal       : " + tgl);
        System.out.println("Item          : " + item);
        System.out.printf("Total         : Rp %,.0f%n", total);
        System.out.printf("Diskon        : Rp %,.0f%n", diskon);
        System.out.printf("Bayar         : Rp %,.0f%n", totalBayar);
        System.out.println("Terima Kasih...:)");
    }
}
