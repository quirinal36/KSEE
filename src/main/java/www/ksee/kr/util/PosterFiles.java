package www.ksee.kr.util;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;
import java.util.UUID;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;

import org.imgscalr.Scalr;

import www.ksee.kr.vo.SymposiumPoster;

/** Stores each poster under a new name in two sizes, so a replaced poster never shares a cached URL. */
public class PosterFiles {
	private static final String NAME = "[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}\\.(jpg|webp)";
	private static final long MAX_PIXELS = 40_000_000L;
	private static final float QUALITY = 0.9f;

	public SymposiumPoster save(InputStream upload) throws IOException {
		BufferedImage source = read(upload);
		String name = UUID.randomUUID() + ".jpg";
		SymposiumPoster poster = new SymposiumPoster();
		poster.setName(name);
		File large = path(SymposiumPoster.LARGE, name);
		File small = path(SymposiumPoster.SMALL, name);
		try {
			BufferedImage image = write(source, SymposiumPoster.LARGE, large);
			poster.setWidth(image.getWidth());
			poster.setHeight(image.getHeight());
			write(source, SymposiumPoster.SMALL, small);
		} catch (IOException | RuntimeException ex) {
			large.delete();
			small.delete();
			throw ex;
		}
		return poster;
	}

	/** Returns the stored file, or null if the size or name is not one of ours. */
	public File find(int size, String name) {
		if (size != SymposiumPoster.SMALL && size != SymposiumPoster.LARGE) return null;
		if (name == null || !name.matches(NAME)) return null;
		File file = path(size, name);
		return file.isFile() ? file : null;
	}

	/** Reads the dimensions from disk instead of trusting the submitted form. */
	public boolean measure(SymposiumPoster poster) throws IOException {
		File large = find(SymposiumPoster.LARGE, poster.getName());
		if (large == null || find(SymposiumPoster.SMALL, poster.getName()) == null) return false;
		try (ImageInputStream input = ImageIO.createImageInputStream(large)) {
			Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
			if (!readers.hasNext()) return false;
			ImageReader reader = readers.next();
			try {
				reader.setInput(input);
				poster.setWidth(reader.getWidth(0));
				poster.setHeight(reader.getHeight(0));
			} finally {
				reader.dispose();
			}
		}
		return true;
	}

	private File path(int size, String name) {
		int dot = name.lastIndexOf('.');
		return new File(new FileUtil().makeUserPath(), name.substring(0, dot) + "-" + size + name.substring(dot));
	}

	private BufferedImage read(InputStream upload) throws IOException {
		try (ImageInputStream input = ImageIO.createImageInputStream(upload)) {
			Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
			if (!readers.hasNext()) throw new IOException("Unsupported image format");
			ImageReader reader = readers.next();
			try {
				reader.setInput(input);
				if ((long) reader.getWidth(0) * reader.getHeight(0) > MAX_PIXELS) {
					throw new IOException("Image is too large");
				}
				return reader.read(0);
			} finally {
				reader.dispose();
			}
		}
	}

	private BufferedImage write(BufferedImage source, int maxWidth, File file) throws IOException {
		BufferedImage scaled = source.getWidth() <= maxWidth ? source
				: Scalr.resize(source, Scalr.Method.ULTRA_QUALITY, Scalr.Mode.FIT_TO_WIDTH, maxWidth);
		// JPEG has no transparency.
		BufferedImage image = new BufferedImage(scaled.getWidth(), scaled.getHeight(), BufferedImage.TYPE_INT_RGB);
		Graphics2D graphics = image.createGraphics();
		graphics.drawImage(scaled, 0, 0, Color.WHITE, null);
		graphics.dispose();

		ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();
		try (ImageOutputStream output = ImageIO.createImageOutputStream(file)) {
			if (output == null) throw new IOException("Could not create poster file");
			ImageWriteParam options = writer.getDefaultWriteParam();
			options.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
			options.setCompressionQuality(QUALITY);
			writer.setOutput(output);
			writer.write(null, new IIOImage(image, null, null), options);
		} finally {
			writer.dispose();
		}
		return image;
	}
}
