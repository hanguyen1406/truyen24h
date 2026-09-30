package com.truyen24h.bootstrap;

import com.truyen24h.model.Chapter;
import com.truyen24h.model.ChapterPage;
import com.truyen24h.model.Manga;
import com.truyen24h.model.User;
import com.truyen24h.repository.ChapterPageRepository;
import com.truyen24h.repository.ChapterRepository;
import com.truyen24h.repository.MangaRepository;
import com.truyen24h.repository.UserRepository;
import com.truyen24h.service.MatrixCipherService;
import com.truyen24h.service.MinioStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

@Component
@Slf4j
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final MangaRepository mangaRepository;
    private final ChapterRepository chapterRepository;
    private final ChapterPageRepository chapterPageRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final MatrixCipherService cipherService;
    private final MinioStorageService storageService;

    @Override
    public void run(String... args) throws Exception {
        if (userRepository.count() > 0 && mangaRepository.count() > 0) {
            log.info("Database already seeded with demo mangas and users.");
            return;
        }

        log.info("=== [Truyen24h] Starting Data Seeder: Initializing Sample Mangas & Encrypted Pages ===");

        // 1. Seed Users
        User admin = User.builder()
                .username("admin")
                .password(passwordEncoder.encode("admin123"))
                .email("admin@truyen24h.vn")
                .role("ROLE_ADMIN")
                .build();
        userRepository.save(admin);

        User reader = User.builder()
                .username("reader")
                .password(passwordEncoder.encode("reader123"))
                .email("reader@truyen24h.vn")
                .role("ROLE_USER")
                .build();
        userRepository.save(reader);
        log.info("Seeded default users: admin/admin123 and reader/reader123");

        // 2. Seed Mangas
        seedManga("Solo Leveling - Tôi Thăng Cấp Một Mình", "solo-leveling",
                "Mười năm trước, sau khi 'Cánh cổng' kết nối thế giới thực và thế giới quái vật mở ra, một số người đã nhận được sức mạnh để săn lùng chúng. Họ được gọi là 'Thợ săn'. Sung Jin-Woo, thợ săn cấp E yếu nhất thế giới, đột ngột nhận được một nhiệm vụ bí mật độc quyền và bắt đầu cuộc hành trình thăng cấp vô tận...",
                "https://images.unsplash.com/photo-1578632767115-351597cf2477?w=600&auto=format&fit=crop&q=80",
                "Chugong", "DUBU (REDICE Studio)", "Action, Fantasy, Manhwa, Shounen, Supernatural", 125400L, 4.9);

        seedManga("Đại Phụng Đả Canh Nhân", "dai-phung-da-canh-nhan",
                "Hứa Thất An, một cảnh sát thời hiện đại xuyên không về triều đại Đại Phụng, trở thành một bổ khoái bị đày ải. Nhờ vào tư duy trinh thám hiện đại và tài năng phá án xuất chúng, hắn dần bước chân vào tổ chức Đả Canh Nhân huyền thoại, khám phá những bí mật kinh thiên động địa...",
                "https://images.unsplash.com/photo-1534447677768-be436bb09401?w=600&auto=format&fit=crop&q=80",
                "Mại Báo Tiểu Lang Quân", "Quang Vinh Studio", "Action, Mystery, Fantasy, Historical, Comedy", 98200L, 4.8);

        seedManga("Ta Là Tà Đế", "ta-la-ta-de",
                "Tạ Diệm, một nam thanh niên đẹp trai phi phàm vô tình xuyên không đến giới tu chân, trở thành đệ tử của Ma Môn. Với hệ thống xuyên qua chư thiên vạn giới, hắn thu hoạch điểm nguyên khí để nâng cấp công pháp, từng bước trở thành Tà Đế chí tôn...",
                "https://images.unsplash.com/photo-1607604276583-eef5d076aa5f?w=600&auto=format&fit=crop&q=80",
                "Thời Đại Mạn Vương", "A Kha Văn Hóa", "Tu Chân, Hệ Thống, Trùng Sinh, Hài Hước", 87400L, 4.7);

        seedManga("Toàn Trí Độc Giả", "toan-tri-doc-gia",
                "Kim Dokja là người duy nhất đọc hết bộ tiểu thuyết mạng dài 3149 chương. Khi chương cuối cùng được xuất bản, thế giới bỗng nhiên biến đổi thành chính bối cảnh tận thế trong cuốn tiểu thuyết đó. Chỉ có Dokja biết được kết cục của thế giới...",
                "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?w=600&auto=format&fit=crop&q=80",
                "Sing-Shong", "Sleepy-C", "Action, Fantasy, Supernatural, Webtoon", 112000L, 4.9);

        log.info("=== [Truyen24h] Data Seeder Completed Successfully! ===");
    }

    private void seedManga(String title, String slug, String desc, String coverUrl, String author, String artist, String genres, Long views, Double rating) throws IOException {
        Manga manga = Manga.builder()
                .title(title)
                .slug(slug)
                .description(desc)
                .coverUrl(coverUrl)
                .author(author)
                .artist(artist)
                .status("ONGOING")
                .genres(genres)
                .views(views)
                .rating(rating)
                .createdAt(LocalDateTime.now().minusDays(10))
                .updatedAt(LocalDateTime.now())
                .build();
        manga = mangaRepository.save(manga);

        // Generate 3 chapters for each manga
        Random rng = new Random(slug.hashCode());
        for (int chNum = 1; chNum <= 3; chNum++) {
            long seed = Math.abs(rng.nextLong()) % 1000000000L + 10000000L;
            Chapter chapter = Chapter.builder()
                    .manga(manga)
                    .chapterNumber((double) chNum)
                    .title("Chương " + chNum + ": " + (chNum == 1 ? "Khởi đầu huyền thoại" : (chNum == 2 ? "Thức tỉnh sức mạnh" : "Cuộc đối đầu kịch tính")))
                    .slug("chuong-" + chNum)
                    .matrixSeed(seed)
                    .totalPages(4)
                    .createdAt(LocalDateTime.now().minusDays(4 - chNum))
                    .build();
            chapter = chapterRepository.save(chapter);

            // Generate 4 manga illustrated pages for each chapter
            for (int pageNum = 1; pageNum <= 4; pageNum++) {
                createAndEncryptMangaPage(chapter, pageNum, seed);
            }
        }
    }

    /**
     * Generates a stylized manga page graphic, encrypts it with the 2D Permutation Matrix cipher,
     * stores it in MinIO / disk, and creates the ChapterPage record.
     */
    private void createAndEncryptMangaPage(Chapter chapter, int pageNum, long seed) throws IOException {
        // Standard comic page dimensions: 600 width x 900 height (or 500x750)
        int width = 500;
        int height = 750;

        BufferedImage rawImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = rawImage.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Background
        Color topColor = new Color(24, 24, 28);
        Color botColor = new Color(15, 15, 18);
        GradientPaint bgPaint = new GradientPaint(0, 0, topColor, 0, height, botColor);
        g2d.setPaint(bgPaint);
        g2d.fillRect(0, 0, width, height);

        // Comic panel borders
        g2d.setColor(new Color(45, 45, 55));
        g2d.setStroke(new BasicStroke(3f));
        g2d.drawRoundRect(15, 15, width - 30, height - 30, 16, 16);

        // Top Header Banner
        g2d.setColor(new Color(255, 77, 77, 40));
        g2d.fillRoundRect(25, 25, width - 50, 60, 12, 12);
        g2d.setColor(new Color(255, 77, 77));
        g2d.setStroke(new BasicStroke(2f));
        g2d.drawRoundRect(25, 25, width - 50, 60, 12, 12);

        g2d.setFont(new Font("Arial", Font.BOLD, 18));
        g2d.setColor(Color.WHITE);
        g2d.drawString(chapter.getManga().getTitle(), 40, 52);
        g2d.setFont(new Font("Arial", Font.PLAIN, 13));
        g2d.setColor(new Color(200, 200, 200));
        g2d.drawString(chapter.getTitle() + " - Trang " + pageNum + "/4", 40, 72);

        // Panel 1: Illustration Box
        int panel1Y = 100;
        int panel1H = 260;
        g2d.setColor(new Color(32, 34, 42));
        g2d.fillRoundRect(30, panel1Y, width - 60, panel1H, 14, 14);
        g2d.setColor(new Color(60, 65, 80));
        g2d.drawRoundRect(30, panel1Y, width - 60, panel1H, 14, 14);

        // Gradient Art Shape inside Panel 1
        Color artColor1 = new Color(pageNum * 45 % 200 + 40, 80, 180 + pageNum * 15 % 70);
        Color artColor2 = new Color(240, 90 + pageNum * 20 % 100, 60);
        GradientPaint artPaint = new GradientPaint(50, panel1Y + 20, artColor1, width - 50, panel1Y + panel1H - 20, artColor2);
        g2d.setPaint(artPaint);
        g2d.fillOval(width / 2 - 80, panel1Y + 30, 160, 160);

        // Manga Speed lines
        g2d.setColor(new Color(255, 255, 255, 30));
        for (int i = 0; i < 12; i++) {
            g2d.drawLine(width / 2, panel1Y + 110, (int) (width / 2 + Math.cos(i * 0.5) * 140), (int) (panel1Y + 110 + Math.sin(i * 0.5) * 140));
        }

        g2d.setFont(new Font("Arial", Font.BOLD, 22));
        g2d.setColor(Color.WHITE);
        String actionText = (pageNum == 1 ? "BẮT ĐẦU CHIẾN ĐẤU!" : (pageNum == 2 ? "KÍCH HOẠT KỸ NĂNG VÔ TẬN!" : (pageNum == 3 ? "TUYỆT KỸ TRẢM MA!" : "HOÀN TẤT THĂNG CẤP!")));
        int textW = g2d.getFontMetrics().stringWidth(actionText);
        g2d.drawString(actionText, (width - textW) / 2, panel1Y + 225);

        // Panel 2: Dialogue & Speech Bubbles
        int panel2Y = 380;
        int panel2H = 220;
        g2d.setColor(new Color(26, 28, 36));
        g2d.fillRoundRect(30, panel2Y, width - 60, panel2H, 14, 14);
        g2d.setColor(new Color(50, 55, 70));
        g2d.drawRoundRect(30, panel2Y, width - 60, panel2H, 14, 14);

        // Speech Bubble
        g2d.setColor(Color.WHITE);
        g2d.fillRoundRect(50, panel2Y + 25, width - 100, 75, 20, 20);
        g2d.setColor(new Color(30, 30, 30));
        g2d.setStroke(new BasicStroke(2f));
        g2d.drawRoundRect(50, panel2Y + 25, width - 100, 75, 20, 20);

        g2d.setFont(new Font("Arial", Font.BOLD, 13));
        g2d.setColor(Color.BLACK);
        String quote1 = (pageNum == 1 ? "\"Kẻ địch xuất hiện ở phía trước, toàn thể chuẩn bị!\"" :
                (pageNum == 2 ? "\"Sức mạnh này... không thể tin được, ma lực đang tăng vọt!\"" :
                        (pageNum == 3 ? "\"Không thể lùi bước! Đây là hy vọng duy nhất của chúng ta!\"" :
                                "\"Hắn đã hạ gục được Boss Hầm Ngục cấp S một mình!\"")));
        g2d.drawString(quote1, 65, panel2Y + 55);

        g2d.setFont(new Font("Arial", Font.ITALIC, 11));
        g2d.setColor(new Color(100, 100, 100));
        g2d.drawString("— [Bản quyền nội dung được bảo vệ bởi Truyen24h VM Matrix Cipher]", 65, panel2Y + 80);

        // Watermark Security Notice at Bottom
        int panel3Y = 620;
        g2d.setColor(new Color(20, 22, 28));
        g2d.fillRoundRect(30, panel3Y, width - 60, 95, 14, 14);
        g2d.setColor(new Color(255, 170, 0, 80));
        g2d.setStroke(new BasicStroke(1.5f));
        g2d.drawRoundRect(30, panel3Y, width - 60, 95, 14, 14);

        g2d.setFont(new Font("Arial", Font.BOLD, 12));
        g2d.setColor(new Color(255, 180, 50));
        g2d.drawString("BẢO VỆ BẢN QUYỀN TRUYEN24H - 2D PERMUTATION CIPHER", 50, panel3Y + 30);

        g2d.setFont(new Font("Arial", Font.PLAIN, 11));
        g2d.setColor(new Color(180, 180, 180));
        g2d.drawString("Ảnh này đã được hoán vị hàng cột & chuyển vị trên ma trận pixel.", 50, panel3Y + 52);
        g2d.drawString("Giải mã trực tiếp trên HTML5 Canvas thông qua Bytecode VM nhúng.", 50, panel3Y + 70);

        g2d.dispose();

        // 3. Encrypt the Image using the Matrix Permutation Cipher
        MatrixCipherService.ScrambledResult result = cipherService.encryptImage(rawImage, seed);

        // Verify mathematical fidelity test
        BufferedImage testDecrypted = cipherService.decryptImage(result.scrambledImage, result.origWidth, result.origHeight, seed);
        boolean fidelityPassed = cipherService.verifyFidelity(rawImage, testDecrypted);
        if (!fidelityPassed) {
            log.error("Fidelity test FAILED for chapter {} page {}", chapter.getId(), pageNum);
        } else {
            log.debug("Fidelity 100.00% verified for chapter {} page {}", chapter.getId(), pageNum);
        }

        // 4. Save Raw Image and Scrambled Image to Storage (MinIO + disk)
        String rawObjectName = String.format("manga-%d/chap-%d/raw-page-%d.png", chapter.getManga().getId(), chapter.getId(), pageNum);
        String scrambledObjectName = String.format("manga-%d/chap-%d/scrambled-page-%d.png", chapter.getManga().getId(), chapter.getId(), pageNum);

        ByteArrayOutputStream rawBaos = new ByteArrayOutputStream();
        ImageIO.write(rawImage, "png", rawBaos);
        storageService.uploadFile(rawObjectName, rawBaos.toByteArray(), "image/png");
        storageService.uploadFile(scrambledObjectName, result.imageBytes, "image/png");

        // 5. Save ChapterPage Entity
        ChapterPage page = ChapterPage.builder()
                .chapter(chapter)
                .pageNumber(pageNum)
                .rawStoragePath(rawObjectName)
                .scrambledStoragePath(scrambledObjectName)
                .origWidth(result.origWidth)
                .origHeight(result.origHeight)
                .scrambledWidth(result.scrambledWidth)
                .scrambledHeight(result.scrambledHeight)
                .build();
        chapterPageRepository.save(page);
    }
}
