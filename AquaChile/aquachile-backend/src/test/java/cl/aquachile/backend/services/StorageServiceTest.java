package cl.aquachile.backend.services;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;

class StorageServiceTest {

    @Test
    void validaTipoYExtensionAntesDeConectarConDrive() {
        GoogleDriveStorageService drive = new GoogleDriveStorageService("", "", new ObjectMapper());
        assertFalse(drive.esRutaDrive(null));
        assertTrue(drive.esRutaDrive("drive:abc|cv.pdf"));
        assertThrows(IllegalArgumentException.class, () -> drive.subirCv("candidatos", 1L, "Ana",
                new MockMultipartFile("cvFile", "cv.exe", "application/octet-stream", new byte[]{1})));
        assertThrows(IllegalStateException.class, () -> drive.subirCv("candidatos", 1L, "Ana",
                new MockMultipartFile("cvFile", "cv.pdf", "application/pdf", new byte[]{1})));
    }

    @Test
    void rechazaRutasDriveInvalidasYConfiguracionAusente() {
        GoogleDriveStorageService drive = new GoogleDriveStorageService("", "", new ObjectMapper());
        assertThrows(IllegalArgumentException.class, () -> drive.obtenerCv("ruta-local"));
        assertThrows(IllegalArgumentException.class, () -> drive.obtenerCv("drive:../archivo"));
        assertThrows(IllegalStateException.class, () -> drive.obtenerCv("drive:archivo_123|cv.pdf"));
    }

    @Test
    void validaCvHistoricoEnSupabaseSinEnviarDatosInvalidos() {
        SupabaseStorageService supabase = new SupabaseStorageService("https://db.example", "key");
        assertThrows(IllegalArgumentException.class, () -> supabase.obtenerCv(" "));
        assertThrows(IllegalArgumentException.class, () -> supabase.subirCv(3L, "Ana", null));
        assertThrows(IllegalArgumentException.class, () -> supabase.subirCv(3L, "Ana",
                new MockMultipartFile("cvFile", "cv.pdf", "text/plain", new byte[]{1})));
        assertThrows(IllegalArgumentException.class, () -> supabase.subirCv(3L, "Ana",
                new MockMultipartFile("cvFile", "cv.exe", "application/pdf", new byte[]{1})));
    }
}
