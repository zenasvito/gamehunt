package com.mycompany.gamehunt.controller;

import com.mycompany.gamehunt.model.Purchase;
import com.mycompany.gamehunt.model.Sale;
import com.mycompany.gamehunt.util.AppContext;
import com.mycompany.gamehunt.util.HibernateUtil;
import net.sf.jasperreports.engine.*;
import org.hibernate.Session;

import javax.sql.DataSource;
import java.io.InputStream;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LaporanController {

    private static final String REPORT_PATH = "/com/mycompany/gamehunt/report/game_hunt.jrxml";

    public static class Ringkasan {
        public final BigDecimal pendapatan, pengeluaran;
        public Ringkasan(BigDecimal pendapatan, BigDecimal pengeluaran) {
            this.pendapatan = pendapatan; this.pengeluaran = pengeluaran;
        }
        public BigDecimal laba() { return pendapatan.subtract(pengeluaran); }
    }

    public Ringkasan ringkasan() {
        try (Session s = HibernateUtil.getSessionFactory().openSession()) {
            BigDecimal in = (BigDecimal) s.createQuery("select sum(x.total) from Sale x").uniqueResult();
            BigDecimal out = (BigDecimal) s.createQuery("select sum(x.total) from Purchase x").uniqueResult();
            return new Ringkasan(in == null ? BigDecimal.ZERO : in, out == null ? BigDecimal.ZERO : out);
        }
    }

    public List<Object[]> rincian() {
        List<Object[]> rows = new ArrayList<>();
        try (Session s = HibernateUtil.getSessionFactory().openSession()) {
            for (Sale x : s.createQuery("from Sale", Sale.class).list())
                rows.add(new Object[]{x.getSoldAt(), "Penjualan", x.getProductName(), x.getSoldBy(), x.getQty(), x.getTotal()});
            for (Purchase x : s.createQuery("from Purchase", Purchase.class).list())
                rows.add(new Object[]{x.getBoughtAt(), "Pembelian", x.getProductName(), x.getSupplierName(), x.getQty(), x.getTotal()});
        }
        rows.sort(Comparator.comparing((Object[] r) -> (LocalDateTime) r[0],
                Comparator.nullsLast(Comparator.reverseOrder())));
        return rows;
    }

    public JasperPrint buatLaporan(String dicetakOleh) throws JRException {
        Ringkasan r = ringkasan();
        Map<String, Object> params = new HashMap<>();
        params.put("TOTAL_PENDAPATAN", r.pendapatan);
        params.put("TOTAL_PENGELUARAN", r.pengeluaran);
        params.put("LABA_KOTOR", r.laba());
        params.put("DICETAK_OLEH", dicetakOleh);
        params.put("TANGGAL_CETAK", LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")));

        DataSource ds = AppContext.get().getBean("dataSource", DataSource.class);
        try (InputStream in = getClass().getResourceAsStream(REPORT_PATH);
             Connection conn = ds.getConnection()) {
            if (in == null) {
                throw new JRException("File game_hunt.jrxml tidak ditemukan di paket com.mycompany.gamehunt.report.");
            }
            JasperReport report = JasperCompileManager.compileReport(in);
            return JasperFillManager.fillReport(report, params, conn);
        } catch (java.io.IOException | SQLException e) {
            throw new JRException(e);
        }
    }

    public void simpanPdf(JasperPrint print, String path) throws JRException {
        JasperExportManager.exportReportToPdfFile(print, path);
    }
}
