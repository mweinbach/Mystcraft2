import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Derives iridium / mithril equipment textures from Thermal Foundation 1.12's platinum ones: every pixel drawn in the
 * platinum palette (the colours of TF 1.12's platinum ingot, nugget, gear, plate, coin and dust) becomes the colour at
 * the same luminance quantile (pixel-weighted) in the target metal's palette (the same TF 1.12 material textures of iridium / mithril);
 * handles, strings and outlines are kept.
 *
 *   java RecolorMetal.java <TF 1.12 textures/items/material> <target metal> <out dir> <platinum texture>...
 */
public class RecolorMetal {

    static double lum(int rgb) {

        return 0.299 * ((rgb >> 16) & 255) + 0.587 * ((rgb >> 8) & 255) + 0.114 * (rgb & 255);
    }

    static List<Integer> palette(File dir, String metal) throws Exception {

        List<Integer> colors = new ArrayList<>();
        for (String form : new String[]{"ingot", "nugget", "gear", "plate", "coin", "dust"}) {
            BufferedImage im = ImageIO.read(new File(dir, form + "_" + metal + ".png"));
            for (int y = 0; y < im.getHeight(); y++) {
                for (int x = 0; x < im.getWidth(); x++) {
                    int p = im.getRGB(x, y);
                    if ((p >>> 24) > 0) {
                        colors.add(p & 0xFFFFFF);
                    }
                }
            }
        }
        List<Integer> list = new ArrayList<>(colors);
        list.sort((a, b) -> Double.compare(lum(a), lum(b)));
        return list;
    }

    static double dist(int a, int b) {

        int dr = ((a >> 16) & 255) - ((b >> 16) & 255), dg = ((a >> 8) & 255) - ((b >> 8) & 255), db = (a & 255) - (b & 255);
        return Math.sqrt(dr * dr + dg * dg + db * db);
    }

    /** Platinum's blues (hue 170-230 degrees, saturated), outlines and shading included. */
    static boolean bluish(int rgb) {

        float[] hsb = java.awt.Color.RGBtoHSB((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, null);
        return hsb[0] * 360 >= 170 && hsb[0] * 360 <= 230 && hsb[1] > 0.25F;
    }

    static int scale(int rgb, double f) {

        int r = (int) (((rgb >> 16) & 255) * f), g = (int) (((rgb >> 8) & 255) * f), b = (int) ((rgb & 255) * f);
        return (r << 16) | (g << 8) | b;
    }

    public static void main(String[] args) throws Exception {

        File material = new File(args[0]);
        String target = args[1];
        File out = new File(args[2]);
        out.mkdirs();
        List<Integer> from = palette(material, "platinum");
        List<Integer> to = palette(material, target);
        for (int i = 3; i < args.length; i++) {
            File file = new File(args[i]);
            BufferedImage im = ImageIO.read(file);
            BufferedImage res = new BufferedImage(im.getWidth(), im.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < im.getHeight(); y++) {
                for (int x = 0; x < im.getWidth(); x++) {
                    int p = im.getRGB(x, y);
                    int rgb = p & 0xFFFFFF;
                    int best = -1;
                    double bestDist = 1e9;
                    for (int k = 0; k < from.size(); k++) {
                        double d = dist(rgb, from.get(k));
                        if (d < bestDist) {
                            bestDist = d;
                            best = k;
                        }
                    }
                    if ((p >>> 24) > 0 && (bestDist <= 20 || bluish(rgb))) {
                        double l = lum(rgb), lo = lum(from.get(0)), hi = lum(from.get(from.size() - 1));
                        if (l < lo) {
                            // Darker than the palette (outlines): the target's darkest colour, darkened alike.
                            rgb = scale(to.get(0), l / lo);
                        } else {
                            // Histogram matching: the target pixel at the same luminance quantile.
                            int below = 0;
                            while (below < from.size() && lum(from.get(below)) <= l) {
                                below++;
                            }
                            double q = (double) below / from.size();
                            rgb = to.get((int) Math.min(to.size() - 1, Math.floor(q * to.size())));
                        }
                    }
                    res.setRGB(x, y, (p & 0xFF000000) | rgb);
                }
            }
            ImageIO.write(res, "png", new File(out, file.getName().replace("platinum", target)));
        }
    }

}
