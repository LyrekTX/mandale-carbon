package com.mandalecarbon.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.Locale;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** Guarda imágenes de productos como archivos locales con nombres generados por la aplicación. */
@Service
public class ImagenProductoService {
    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final int MAX_DIMENSION = 8_000;
    private static final long MAX_PIXELS = 40_000_000L;
    private final Path directorio;

    public ImagenProductoService(@Value("${app.upload.directory:./uploads/productos}") String ubicacion) {
        this.directorio = Path.of(ubicacion).toAbsolutePath().normalize();
    }

    public String guardar(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) return null;
        if (archivo.getSize() > MAX_BYTES) throw new IllegalArgumentException("La imagen no puede superar 5 MB.");

        String extension = extensionValida(archivo);
        String nombre = UUID.randomUUID() + "." + extension;
        Path destino = directorio.resolve(nombre).normalize();
        if (!destino.startsWith(directorio)) throw new IllegalArgumentException("No se pudo guardar la imagen.");

        try {
            Files.createDirectories(directorio);
            try (var contenido = archivo.getInputStream()) {
                Files.copy(contenido, destino);
            }
            return "/uploads/productos/" + nombre;
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar la imagen. Revisa los permisos de la carpeta uploads.", e);
        }
    }

    public void eliminar(String url) {
        if (url == null || !url.startsWith("/uploads/productos/")) return;
        String nombre = url.substring("/uploads/productos/".length());
        Path archivo = directorio.resolve(nombre).normalize();
        if (!archivo.startsWith(directorio) || archivo.equals(directorio)) return;
        try {
            Files.deleteIfExists(archivo);
        } catch (IOException ignored) {
            // El archivo viejo no afecta la imagen guardada en la base de datos.
        }
    }

    private static String extensionValida(MultipartFile archivo) {
        try (var contenido = archivo.getInputStream();
             ImageInputStream entrada = ImageIO.createImageInputStream(contenido)) {
            if (entrada == null) throw new IllegalArgumentException("El archivo no es una imagen PNG o JPEG válida.");
            Iterator<ImageReader> lectores = ImageIO.getImageReaders(entrada);
            if (!lectores.hasNext()) throw new IllegalArgumentException("El archivo no es una imagen PNG o JPEG válida.");
            ImageReader lector = lectores.next();
            try {
                lector.setInput(entrada, true, true);
                String formato = lector.getFormatName().toLowerCase(Locale.ROOT);
                int ancho = lector.getWidth(0);
                int alto = lector.getHeight(0);
                if (ancho < 1 || alto < 1 || ancho > MAX_DIMENSION || alto > MAX_DIMENSION
                        || (long) ancho * alto > MAX_PIXELS) {
                    throw new IllegalArgumentException("La imagen es demasiado grande. Usa una de hasta 8000 × 8000 píxeles.");
                }
                if (formato.equals("png")) return "png";
                if (formato.equals("jpeg") || formato.equals("jpg")) return "jpg";
                throw new IllegalArgumentException("Formato no compatible. Sube una imagen JPG o PNG.");
            } finally {
                lector.dispose();
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("No se pudo leer la imagen. Sube un archivo JPG o PNG válido.", e);
        }
    }
}
