package com.ibrahimahmads.github.vbooth.service.impl;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.ibrahimahmads.github.vbooth.exception.custom.BusinessRuleException;
import com.ibrahimahmads.github.vbooth.exception.custom.FileStorageException;
import com.ibrahimahmads.github.vbooth.service.CloudinaryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CloudinaryServiceImpl implements CloudinaryService {
    private final Cloudinary cloudinary;
    @Override
    public String uploadImage(MultipartFile file) {
        if (!Objects.requireNonNull(file.getContentType()).startsWith("image/")){
            throw new BusinessRuleException("File harus berupa gambar!");
        }
        try{
            Map<String,Object> result = upload(file,"grettings-photos", "image");
            return result.get("secure_url").toString();
        }catch (IOException e){
            log.error("Gagal mengunggah Image ke Cloudinary: {}", e.getMessage());
            throw new FileStorageException("Gagal mengunggah image ke Cloudinary, Silahkan coba lagi" );
        }
    }

    @Override
    public String uploadImageFrame(MultipartFile file) {
        if (!Objects.requireNonNull(file.getContentType()).startsWith("image/")){
            throw new BusinessRuleException("File harus berupa gambar!");
        }
        try{
            Map<String, Object> result = upload(file, "overlay-photos", "image");
            return result.get("secure_url").toString();
        }catch (IOException e){
            log.error("Gagal mengunggah Image Frame ke Cloudinary: {}", e.getMessage());
            throw new FileStorageException("Gagal mengunggah image frame ke Cloudinary, Silahkan coba lagi" );
        }
    }

    @Override
    public String uploadAudio(MultipartFile file) {
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("audio/")) {
            throw new BusinessRuleException("File harus berupa audio!");
        }

        try {
            Map<String, Object> result = upload(file,"greetings-audios","video");
            return result.get("secure_url").toString();
        } catch (IOException e) {
            log.error("Gagal mengunggah audio ke Cloudinary: {}", e.getMessage());
            throw new FileStorageException("Gagal mengunggah audio ke Cloudinary, Silahkan coba lagi" );
        }
    }

    @Override
    public void deleteFile(String fileUrl, String resourceType) {
        if (fileUrl == null || fileUrl.isBlank()) {
            throw new BusinessRuleException("URL file tidak valid");
        }

        try {
            String publicId = extractPublicIdFromUrl(fileUrl);

            if (publicId != null) {
                cloudinary.uploader().destroy(publicId, ObjectUtils.asMap(
                        "resource_type", resourceType
                ));
            }
        } catch (Exception e) {
            log.warn("Gagal menghapus file lama dari Cloudinary: {}", e.getMessage());
        }
    }

    private String extractPublicIdFromUrl(String url) {
        try {
            int uploadIndex = url.indexOf("/upload/");
            if (uploadIndex == -1) return null;
            
            String pathAfterUpload = url.substring(uploadIndex + 8);

            if (pathAfterUpload.startsWith("v")) {
                int firstSlash = pathAfterUpload.indexOf("/");
                pathAfterUpload = pathAfterUpload.substring(firstSlash + 1);
            }

            int lastDot = pathAfterUpload.lastIndexOf(".");
            if (lastDot != -1) {
                pathAfterUpload = pathAfterUpload.substring(0, lastDot);
            }

            return pathAfterUpload;
        } catch (Exception e) {
            log.warn("Gagal mengambil public_id dari URL: {}", e.getMessage());
            return null;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Map<String, Object> upload(MultipartFile file, String folder, String resourceType) throws IOException {
        Map options = ObjectUtils.asMap(
                "folder", folder,
                "public_id", UUID.randomUUID().toString(),
                "resource_type", resourceType
        );
        return (Map<String, Object>) cloudinary.uploader().upload(file.getBytes(), options);
    }
}
