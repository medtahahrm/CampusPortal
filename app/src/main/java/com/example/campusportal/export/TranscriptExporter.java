package com.example.campusportal.export;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.TextPaint;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.example.campusportal.R;
import com.example.campusportal.data.CampusRepository;
import com.example.campusportal.data.Grade;
import com.example.campusportal.data.GradeStats;
import com.example.campusportal.data.Session;
import com.example.campusportal.ui.Ui;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * Génère un relevé de notes PDF (format A4) pour l'étudiant connecté et l'ouvre / le partage.
 * Utilise android.graphics.pdf.PdfDocument : aucune librairie externe.
 */
public final class TranscriptExporter {

    private static final int PAGE_W = 595;   // A4 en points
    private static final int PAGE_H = 842;
    private static final int MARGIN = 40;
    private static final int FOOTER_H = 50;
    private static final int ROW_H = 24;

    private static final int C_PRIMARY = Color.parseColor("#4F46E5");
    private static final int C_GRAD_MID = Color.parseColor("#6D28D9");
    private static final int C_GRAD_END = Color.parseColor("#9333EA");
    private static final int C_PRIMARY_LIGHT = Color.parseColor("#E0E7FF");
    private static final int C_ZEBRA = Color.parseColor("#F5F6FB");
    private static final int C_TEXT = Color.parseColor("#1F2330");
    private static final int C_MUTED = Color.parseColor("#6B7280");
    private static final int C_DIVIDER = Color.parseColor("#E5E7EB");
    private static final int C_GOOD = Color.parseColor("#16A34A");
    private static final int C_MID = Color.parseColor("#D97706");
    private static final int C_BAD = Color.parseColor("#DC2626");

    /** Un seul thread partagé pour toutes les exportations. */
    private static final java.util.concurrent.ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    private TranscriptExporter() {}

    /** Génère le relevé en arrière-plan puis propose de l'ouvrir. */
    public static void exportAndOpen(Activity activity) {
        Context app = activity.getApplicationContext();
        String username = Session.getUsername(app);
        String fullName = Session.getFullName(app);
        String semester = Session.getSemester(app);

        Toast.makeText(activity, R.string.transcript_generating, Toast.LENGTH_SHORT).show();
        Handler main = new Handler(Looper.getMainLooper());

        EXECUTOR.execute(() -> {
            List<Grade> grades = CampusRepository.gradesForStudent(app, username, null);
            File file = null;
            String error = null;
            if (grades.isEmpty()) {
                error = app.getString(R.string.transcript_no_grades);
            } else {
                try {
                    file = generate(app, fullName, username, semester, grades);
                } catch (IOException e) {
                    error = app.getString(R.string.transcript_error);
                }
            }
            final File result = file;
            final String message = error;
            main.post(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                if (result == null) {
                    Toast.makeText(activity, message, Toast.LENGTH_LONG).show();
                } else {
                    open(activity, result);
                }
            });
        });
    }

    private static void open(Activity activity, File file) {
        Uri uri = FileProvider.getUriForFile(activity, activity.getPackageName() + ".fileprovider", file);
        Intent view = new Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/pdf")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            activity.startActivity(Intent.createChooser(view, activity.getString(R.string.transcript_open_with)));
        } catch (ActivityNotFoundException e) {
            // Aucune visionneuse PDF : on propose le partage (Drive, e-mail, WhatsApp…)
            Intent send = new Intent(Intent.ACTION_SEND)
                    .setType("application/pdf")
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            activity.startActivity(Intent.createChooser(send, activity.getString(R.string.transcript_share)));
        }
    }

    // ------------------------------------------------------------------ Génération

    static File generate(Context ctx, String fullName, String username, String semester,
                         List<Grade> grades) throws IOException {
        GradeStats stats = GradeStats.of(grades);
        String generatedAt = new SimpleDateFormat("dd/MM/yyyy 'à' HH:mm", Locale.FRANCE).format(new Date());

        PdfDocument doc = new PdfDocument();
        PageState ps = new PageState(doc);
        ps.newPage();

        Canvas c = ps.canvas;
        TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG);

        // --- En-tête dégradé
        Paint band = new Paint(Paint.ANTI_ALIAS_FLAG);
        band.setShader(new LinearGradient(0, 0, PAGE_W, 0,
                new int[]{C_PRIMARY, C_GRAD_MID, C_GRAD_END}, null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, PAGE_W, 110, band);
        Paint bubble = new Paint(Paint.ANTI_ALIAS_FLAG);
        bubble.setColor(Color.argb(28, 255, 255, 255));
        c.drawCircle(PAGE_W - 40, 10, 70, bubble);
        c.drawCircle(PAGE_W - 130, 120, 40, bubble);

        text(c, p, "Relevé de notes", MARGIN, 56, 24, Color.WHITE, true, Paint.Align.LEFT);
        text(c, p, "Campus Portal  ·  Année universitaire " + academicYear(), MARGIN, 80, 11,
                Color.argb(220, 255, 255, 255), false, Paint.Align.LEFT);

        // --- Bloc étudiant
        int y = 150;
        text(c, p, "ÉTUDIANT", MARGIN, y, 9, C_MUTED, true, Paint.Align.LEFT);
        text(c, p, fullName.isEmpty() ? username : fullName, MARGIN, y + 20, 16, C_TEXT, true, Paint.Align.LEFT);
        String details = "Identifiant : @" + username
                + (semester.isEmpty() ? "" : "     Semestre : " + semester);
        text(c, p, details, MARGIN, y + 38, 10, C_MUTED, false, Paint.Align.LEFT);

        // --- Encadré moyenne
        RectF box = new RectF(PAGE_W - MARGIN - 170, y - 18, PAGE_W - MARGIN, y + 48);
        Paint boxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        boxPaint.setColor(C_ZEBRA);
        c.drawRoundRect(box, 10, 10, boxPaint);
        int avgColor = gradeColor(stats.average);
        text(c, p, "MOYENNE GÉNÉRALE", box.left + 14, box.top + 18, 8, C_MUTED, true, Paint.Align.LEFT);
        text(c, p, Grade.formatScore(stats.average) + " / 20", box.left + 14, box.top + 42, 18, avgColor, true, Paint.Align.LEFT);
        text(c, p, "Mention : " + Ui.mention(stats.average), box.left + 14, box.top + 58, 9, C_TEXT, false, Paint.Align.LEFT);

        // --- Tableau des notes
        y = 236;
        text(c, p, "Détail des évaluations", MARGIN, y, 13, C_TEXT, true, Paint.Align.LEFT);
        y += 14;
        y = tableHeader(c, p, y);

        for (int i = 0; i < grades.size(); i++) {
            if (y + ROW_H > PAGE_H - FOOTER_H) {
                footer(ps.canvas, p, ps.number, generatedAt);
                ps.newPage();
                c = ps.canvas;
                y = tableHeader(c, p, MARGIN);
            }
            Grade g = grades.get(i);
            if (i % 2 == 1) {
                Paint zebra = new Paint();
                zebra.setColor(C_ZEBRA);
                c.drawRect(MARGIN, y, PAGE_W - MARGIN, y + ROW_H, zebra);
            }
            int base = y + 16;
            text(c, p, fit(p, g.courseTitle, 185, 10), MARGIN + 8, base, 10, C_TEXT, false, Paint.Align.LEFT);
            text(c, p, fit(p, g.examName == null ? "" : g.examName, 145, 10), 240, base, 10, C_TEXT, false, Paint.Align.LEFT);
            text(c, p, g.date == null ? "" : g.date, 392, base, 10, C_MUTED, false, Paint.Align.LEFT);
            text(c, p, Grade.formatScore(g.score) + "/20", PAGE_W - MARGIN - 8, base, 10,
                    gradeColor(g.score), true, Paint.Align.RIGHT);
            y += ROW_H;
        }

        // --- Moyennes par cours (barres horizontales)
        Map<String, Double> byCourse = CampusRepository.averageByCourse(grades);
        int needed = 40 + byCourse.size() * 26;
        if (y + needed > PAGE_H - FOOTER_H) {
            footer(ps.canvas, p, ps.number, generatedAt);
            ps.newPage();
            c = ps.canvas;
            y = MARGIN;
        }
        y += 32;
        text(c, p, "Moyennes par cours", MARGIN, y, 13, C_TEXT, true, Paint.Align.LEFT);
        y += 14;
        float barLeft = MARGIN + 200, barMax = PAGE_W - MARGIN - 60 - barLeft;
        Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        track.setColor(C_DIVIDER);
        Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
        for (Map.Entry<String, Double> e : byCourse.entrySet()) {
            double avg = e.getValue();
            text(c, p, fit(p, e.getKey(), 190, 10), MARGIN, y + 14, 10, C_TEXT, false, Paint.Align.LEFT);
            c.drawRoundRect(new RectF(barLeft, y + 6, barLeft + barMax, y + 16), 5, 5, track);
            bar.setColor(gradeColor(avg));
            c.drawRoundRect(new RectF(barLeft, y + 6, barLeft + (float) (barMax * avg / 20.0), y + 16), 5, 5, bar);
            text(c, p, Grade.formatScore(avg), PAGE_W - MARGIN, y + 15, 10, gradeColor(avg), true, Paint.Align.RIGHT);
            y += 26;
        }

        // --- Synthèse
        y += 12;
        String summary = stats.count + " évaluation(s)  ·  Note min. " + Grade.formatScore(stats.min)
                + "  ·  Note max. " + Grade.formatScore(stats.max)
                + "  ·  Taux de réussite " + Math.round(stats.passRate * 100) + " %";
        if (y + 20 < PAGE_H - FOOTER_H) {
            text(c, p, summary, MARGIN, y, 9, C_MUTED, false, Paint.Align.LEFT);
        }

        footer(ps.canvas, p, ps.number, generatedAt);
        doc.finishPage(ps.page);

        File dir = new File(ctx.getCacheDir(), "transcripts");
        if (!dir.exists() && !dir.mkdirs()) throw new IOException("mkdirs");
        File file = new File(dir, "releve_" + username + ".pdf");
        try (FileOutputStream out = new FileOutputStream(file)) {
            doc.writeTo(out);
        } finally {
            doc.close();
        }
        return file;
    }

    /** Gère la création des pages successives. */
    private static final class PageState {
        final PdfDocument doc;
        PdfDocument.Page page;
        Canvas canvas;
        int number = 0;

        PageState(PdfDocument doc) { this.doc = doc; }

        void newPage() {
            if (page != null) doc.finishPage(page);
            number++;
            page = doc.startPage(new PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, number).create());
            canvas = page.getCanvas();
        }
    }

    private static int tableHeader(Canvas c, TextPaint p, int y) {
        Paint head = new Paint(Paint.ANTI_ALIAS_FLAG);
        head.setColor(C_PRIMARY_LIGHT);
        c.drawRoundRect(new RectF(MARGIN, y, PAGE_W - MARGIN, y + ROW_H), 6, 6, head);
        int base = y + 16;
        text(c, p, "COURS", MARGIN + 8, base, 9, C_PRIMARY, true, Paint.Align.LEFT);
        text(c, p, "ÉVALUATION", 240, base, 9, C_PRIMARY, true, Paint.Align.LEFT);
        text(c, p, "DATE", 392, base, 9, C_PRIMARY, true, Paint.Align.LEFT);
        text(c, p, "NOTE", PAGE_W - MARGIN - 8, base, 9, C_PRIMARY, true, Paint.Align.RIGHT);
        return y + ROW_H;
    }

    private static void footer(Canvas c, TextPaint p, int pageNumber, String generatedAt) {
        Paint line = new Paint();
        line.setColor(C_DIVIDER);
        int y = PAGE_H - FOOTER_H + 14;
        c.drawLine(MARGIN, y, PAGE_W - MARGIN, y, line);
        text(c, p, "Généré automatiquement par Campus Portal le " + generatedAt, MARGIN, y + 18, 8,
                C_MUTED, false, Paint.Align.LEFT);
        text(c, p, "Page " + pageNumber, PAGE_W - MARGIN, y + 18, 8, C_MUTED, false, Paint.Align.RIGHT);
    }

    private static void text(Canvas c, TextPaint p, CharSequence s, float x, float y, float size,
                             int color, boolean bold, Paint.Align align) {
        p.setTextSize(size);
        p.setColor(color);
        p.setFakeBoldText(bold);
        p.setTextAlign(align);
        c.drawText(s, 0, s.length(), x, y, p);
    }

    private static CharSequence fit(TextPaint p, String s, float width, float size) {
        p.setTextSize(size);
        p.setFakeBoldText(false);
        return TextUtils.ellipsize(s, p, width, TextUtils.TruncateAt.END);
    }

    /** "2026-2027" (l'année universitaire commence en septembre). */
    private static String academicYear() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        int year = c.get(java.util.Calendar.YEAR);
        int start = c.get(java.util.Calendar.MONTH) >= java.util.Calendar.SEPTEMBER ? year : year - 1;
        return start + "-" + (start + 1);
    }

    private static int gradeColor(double score) {
        if (score >= 14) return C_GOOD;
        if (score >= 10) return C_MID;
        return C_BAD;
    }
}
