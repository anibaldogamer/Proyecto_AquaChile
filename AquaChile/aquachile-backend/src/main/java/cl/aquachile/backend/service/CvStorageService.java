package cl.aquachile.backend.service;

import cl.aquachile.backend.services.GoogleDriveStorageService;
import cl.aquachile.backend.services.SupabaseStorageService;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class CvStorageService {
    private final GoogleDriveStorageService googleDriveStorageService;
    private final SupabaseStorageService supabaseStorageService;

    public CvStorageService(GoogleDriveStorageService googleDriveStorageService,
            SupabaseStorageService supabaseStorageService) {
        this.googleDriveStorageService = googleDriveStorageService;
        this.supabaseStorageService = supabaseStorageService;
    }

    public String subirCv(Long idCandidato, String nombre, MultipartFile archivo) {
        return googleDriveStorageService.subirCv("candidatos", idCandidato, nombre, archivo);
    }

    public String subirCvPostulacion(Long idPostulacion, String nombre, MultipartFile archivo) {
        return googleDriveStorageService.subirCv("postulaciones", idPostulacion, nombre, archivo);
    }

    public byte[] obtenerCv(String ruta) {
        return googleDriveStorageService.esRutaDrive(ruta)
                ? googleDriveStorageService.obtenerCv(ruta)
                : supabaseStorageService.obtenerCv(ruta);
    }

    public byte[] obtenerCvPostulacion(String ruta) {
        return obtenerCv(ruta);
    }
}
