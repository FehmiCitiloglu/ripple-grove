import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;

public class GenerateBitmapFont {

    private static final String CHAR_SET;
    static {
        StringBuilder sb = new StringBuilder();
        for (int c = 32; c <= 126; c++) {
            sb.append((char) c);
        }
        // Full Turkish characters + typography & UI symbols
        sb.append("ÇçĞğİıÖöŞşÜüÂâ•★☆✓");
        CHAR_SET = sb.toString();
    }

    public static void main(String[] args) throws Exception {
        File outDir = new File("android/assets/fonts");
        outDir.mkdirs();

        // 1. Display / Title / Button font (40px Bold with soft shadow)
        generateFontFile(
            outDir,
            "ripple_display",
            new Font("SansSerif", Font.BOLD, 40),
            1024,
            512,
            true
        );

        // 2. Body / Caption / Counter font (26px Plain/Medium for crisp 1:1 readability)
        generateFontFile(
            outDir,
            "ripple_body",
            new Font("SansSerif", Font.BOLD, 26),
            512,
            512,
            false
        );

        // 3. Keep ripple_font as alias of ripple_display for backward compatibility
        generateFontFile(
            outDir,
            "ripple_font",
            new Font("SansSerif", Font.BOLD, 34),
            512,
            512,
            true
        );

        System.out.println("Generated ripple_display, ripple_body, and ripple_font successfully!");
    }

    private static void generateFontFile(
        File outDir,
        String baseName,
        Font font,
        int texWidth,
        int texHeight,
        boolean strongShadow
    ) throws Exception {
        BufferedImage img = new BufferedImage(texWidth, texHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setFont(font);

        FontMetrics fm = g.getFontMetrics();
        int lineHeight = fm.getHeight() + 8;
        int base = fm.getAscent() + 3;

        String pngName = baseName + ".png";
        String fntName = baseName + ".fnt";

        StringBuilder fnt = new StringBuilder();
        fnt.append("info face=\"").append(baseName).append("\" size=").append(font.getSize())
           .append(" bold=1 italic=0 charset=\"\" unicode=1 stretchH=100 smooth=1 aa=1 padding=3,3,3,3 spacing=1,1\n");
        fnt.append("common lineHeight=").append(lineHeight)
           .append(" base=").append(base)
           .append(" scaleW=").append(texWidth)
           .append(" scaleH=").append(texHeight)
           .append(" pages=1 packed=0\n");
        fnt.append("page id=0 file=\"").append(pngName).append("\"\n");
        fnt.append("chars count=").append(CHAR_SET.length()).append("\n");

        int curX = 6;
        int curY = 6;

        for (int i = 0; i < CHAR_SET.length(); i++) {
            char ch = CHAR_SET.charAt(i);
            String s = String.valueOf(ch);
            int charW = Math.max(fm.charWidth(ch), 4);
            int boxW = charW + 10;
            int boxH = lineHeight;

            if (curX + boxW >= texWidth - 6) {
                curX = 6;
                curY += boxH + 4;
            }

            // Soft dark forest shadow/outline for readability on cozy pastel backgrounds
            int shadowAlpha = strongShadow ? 175 : 135;
            g.setColor(new Color(6, 24, 20, shadowAlpha));
            g.drawString(s, curX + 5, curY + base + 2);
            if (strongShadow) {
                g.setColor(new Color(6, 24, 20, 110));
                g.drawString(s, curX + 3, curY + base + 1);
            }

            // Pure white foreground so libGDX vertex tinting applies exact cream/gold/mint tokens
            g.setColor(Color.WHITE);
            g.drawString(s, curX + 4, curY + base);

            fnt.append(String.format(
                "char id=%d x=%d y=%d width=%d height=%d xoffset=-2 yoffset=0 xadvance=%d page=0 chnl=0\n",
                (int) ch, curX, curY, boxW, boxH, charW + 2
            ));

            curX += boxW + 4;
        }
        g.dispose();

        ImageIO.write(img, "PNG", new File(outDir, pngName));
        try (FileWriter fw = new FileWriter(new File(outDir, fntName))) {
            fw.write(fnt.toString());
        }
    }
}
