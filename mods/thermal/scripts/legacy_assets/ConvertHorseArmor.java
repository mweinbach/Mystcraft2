import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Converts Thermal Foundation 1.12's horse armor textures (128x128, the UV layout of 1.12's ModelHorse) to the 64x64
 * layout of 1.19's HorseModel, face by face (box UV: both versions lay out a box's six faces the same way, so each
 * face of a 1.19 cube is resampled, nearest neighbour, from the same face of the matching 1.12 cube).
 *
 *   java ConvertHorseArmor.java <1.12 textures/horse_armor dir> <out dir>
 */
public class ConvertHorseArmor {

    /** A box-UV cube: texture offset and size. */
    record Box(int u, int v, int w, int h, int d) {

        int[] face(String f) {

            return switch (f) {
                case "top" -> new int[]{u + d, v, w, d};
                case "bottom" -> new int[]{u + d + w, v, w, d};
                case "right" -> new int[]{u, v + d, d, h};
                case "front" -> new int[]{u + d, v + d, w, h};
                case "left" -> new int[]{u + d + w, v + d, d, h};
                case "back" -> new int[]{u + 2 * d + w, v + d, w, h};
                default -> throw new IllegalArgumentException(f);
            };
        }
    }

    static final String[] FACES = {"top", "bottom", "right", "front", "left", "back"};

    static void blit(BufferedImage src, int[] s, BufferedImage dst, int[] t) {

        for (int y = 0; y < t[3]; y++) {
            for (int x = 0; x < t[2]; x++) {
                int sx = s[0] + x * s[2] / t[2];
                int sy = s[1] + y * s[3] / t[3];
                dst.setRGB(t[0] + x, t[1] + y, src.getRGB(sx, sy));
            }
        }
    }

    static void cube(BufferedImage src, Box from, BufferedImage dst, Box to) {

        for (String f : FACES) {
            blit(src, from.face(f), dst, to.face(f));
        }
    }

    public static void main(String[] args) throws Exception {

        File in = new File(args[0]);
        File out = new File(args[1]);
        out.mkdirs();
        for (File file : in.listFiles((dir, name) -> name.endsWith(".png"))) {
            BufferedImage src = ImageIO.read(file);
            int scale = src.getWidth() / 128;
            if (scale != 1) {
                throw new IllegalStateException(file + " is not 128x128");
            }
            BufferedImage dst = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
            // 1.12 ModelHorse (128x128)            -> 1.19 HorseModel (64x64)
            cube(src, new Box(0, 34, 10, 10, 24), dst, new Box(0, 32, 10, 10, 22)); // body
            cube(src, new Box(0, 12, 4, 14, 8), dst, new Box(0, 35, 4, 12, 7)); // neck -> head_parts
            cube(src, new Box(0, 0, 5, 5, 7), dst, new Box(0, 13, 6, 5, 7)); // head
            cube(src, new Box(58, 0, 2, 16, 4), dst, new Box(56, 36, 2, 16, 2)); // mane
            // Mouth: 1.12's upper (4x3x6) and lower (4x2x5) jaw become 1.19's single 4x5x5 upper_mouth.
            Box mouth = new Box(0, 25, 4, 5, 5);
            Box upper = new Box(24, 18, 4, 3, 6);
            Box lower = new Box(24, 27, 4, 2, 5);
            blit(src, upper.face("top"), dst, mouth.face("top"));
            blit(src, lower.face("bottom"), dst, mouth.face("bottom"));
            for (String f : new String[]{"right", "front", "left", "back"}) {
                int[] t = mouth.face(f);
                blit(src, upper.face(f), dst, new int[]{t[0], t[1], t[2], 3});
                blit(src, lower.face(f), dst, new int[]{t[0], t[1] + 3, t[2], 2});
            }
            // Legs: 1.19 draws all four legs from one 4x11x4 cube; 1.12's armor covers the upper leg (4x9x5, the
            // back right leg), which becomes the top 9 rows of the side faces.
            Box leg = new Box(48, 21, 4, 11, 4);
            Box src112 = new Box(96, 29, 4, 9, 5);
            blit(src, src112.face("top"), dst, leg.face("top"));
            for (String f : new String[]{"right", "front", "left", "back"}) {
                int[] t = leg.face(f);
                blit(src, src112.face(f), dst, new int[]{t[0], t[1], t[2], 9});
            }
            ImageIO.write(dst, "png", new File(out, file.getName()));
        }
    }

}
