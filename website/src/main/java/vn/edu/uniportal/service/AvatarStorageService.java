package vn.edu.uniportal.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

@Service
public class AvatarStorageService {

    public String store(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            return null;
        }

        if (file.getSize() > 5 * 1024 * 1024) {
            throw new BusinessException("Ảnh không được vượt quá 5MB.");
        }

        try {

            BufferedImage image;

            try (var input = file.getInputStream()) {
                image = ImageIO.read(input);
            }

            if (image == null) {
                throw new BusinessException("File ảnh không hợp lệ.");
            }

            Path dir = Paths.get("uploads", "avatars");

            Files.createDirectories(dir);

            String filename = UUID.randomUUID() + ".png";

            if (!ImageIO.write(image, "png", dir.resolve(filename).toFile())) {
                throw new BusinessException("Không thể xử lý ảnh.");
            }

            return "/uploads/avatars/" + filename;

        } catch (IOException e) {
            throw new BusinessException("Không thể lưu ảnh đại diện.");
        }
    }
}
