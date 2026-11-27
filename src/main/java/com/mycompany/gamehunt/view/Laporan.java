package com.mycompany.gamehunt.view;

import com.mycompany.gamehunt.controller.LaporanController;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.view.JasperViewer;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class Laporan extends JPanel {
    private final LaporanController controller = new LaporanController();
    private final String user;
    private final DecimalFormat rp = new DecimalFormat("#,##0.00");
    private final DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");
    private final JLabel lblIncome = new JLabel("-"), lblExpense = new JLabel("-"), lblProfit = new JLabel("-");
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Jenis", "Waktu", "Game", "Kasir / Supplier", "Jumlah", "Total"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };

    public Laporan(String user) {
        this.user = user;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel ringkasan = new JPanel(new GridLayout(3, 2, 10, 6));
        ringkasan.setBorder(BorderFactory.createTitledBorder("Laporan Keuangan Ringkas"));
        ringkasan.add(new JLabel("Total Pendapatan (Penjualan)")); ringkasan.add(lblIncome);
        ringkasan.add(new JLabel("Total Pengeluaran (Restok)")); ringkasan.add(lblExpense);
        ringkasan.add(new JLabel("Laba Kotor")); ringkasan.add(lblProfit);

        JButton hitung = new JButton("Hitung Ulang");
        JButton preview = new JButton("Pratinjau Laporan (Jasper)");
        JButton pdf = new JButton("Simpan PDF");
        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.LEFT));
        tombol.add(hitung); tombol.add(preview); tombol.add(pdf);

        JPanel atas = new JPanel(new BorderLayout());
        atas.add(ringkasan, BorderLayout.CENTER);
        atas.add(tombol, BorderLayout.SOUTH);
        add(atas, BorderLayout.NORTH);

        JTable tbl = new JTable(model);
        tbl.setShowGrid(false);
        tbl.setShowHorizontalLines(false);
        tbl.setShowVerticalLines(false);
        tbl.setIntercellSpacing(new Dimension(0, 0));
        tbl.setFillsViewportHeight(true);
        JScrollPane sp = new JScrollPane(tbl);
        sp.setBorder(BorderFactory.createTitledBorder("Data Transaksi"));
        add(sp, BorderLayout.CENTER);

        hitung.addActionListener(e -> refresh());
        preview.addActionListener(e -> preview());
        pdf.addActionListener(e -> savePdf());
        refresh();
    }

    public void refresh() {
        try {
            LaporanController.Ringkasan r = controller.ringkasan();
            lblIncome.setText("Rp " + rp.format(r.pendapatan));
            lblExpense.setText("Rp " + rp.format(r.pengeluaran));
            lblProfit.setText("Rp " + rp.format(r.laba()));
            loadData();
        } catch (Exception e) { JOptionPane.showMessageDialog(this, e.getMessage()); }
    }

    private void loadData() {
        model.setRowCount(0);
        List<Object[]> rows = controller.rincian();
        for (Object[] r : rows) {
            LocalDateTime t = (LocalDateTime) r[0];
            model.addRow(new Object[]{r[1], t == null ? "" : t.format(fmt), r[2], r[3], r[4], r[5]});
        }
    }

    private void preview() {
        try {
            JasperPrint print = controller.buatLaporan(user);
            JasperViewer.viewReport(print, false);      
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Gagal membuat laporan:\n" + e.getMessage());
        }
    }

    private void savePdf() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("laporan_keuangan.pdf"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        String path = fc.getSelectedFile().getAbsolutePath();
        if (!path.toLowerCase().endsWith(".pdf")) path += ".pdf";
        try {
            controller.simpanPdf(controller.buatLaporan(user), path);
            JOptionPane.showMessageDialog(this, "Laporan tersimpan:\n" + path);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Gagal menyimpan PDF:\n" + e.getMessage());
        }
    }
}
