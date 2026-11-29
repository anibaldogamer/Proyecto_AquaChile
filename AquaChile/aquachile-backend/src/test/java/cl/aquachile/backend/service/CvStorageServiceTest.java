package cl.aquachile.backend.service;

import cl.aquachile.backend.services.GoogleDriveStorageService;
import cl.aquachile.backend.services.SupabaseStorageService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CvStorageServiceTest {

    @Test
    void delegaSubidasYRecuperaDesdeElAlmacenamientoCorrespondiente() {
        GoogleDriveStorageService drive = mock(GoogleDriveStorageService.class);
        SupabaseStorageService supabase = mock(SupabaseStorageService.class);
        CvStorageService service = new CvStorageService(drive, supabase);
        MockMultipartFile file = new MockMultipartFile("cvFile", "cv.pdf", "application/pdf", new byte[]{1});
        when(drive.subirCv("candidatos", 1L, "Ana", file)).thenReturn("drive:abc|cv.pdf");
        when(drive.esRutaDrive("drive:abc|cv.pdf")).thenReturn(true);
        when(drive.obtenerCv("drive:abc|cv.pdf")).thenReturn(new byte[]{1});
        when(drive.esRutaDrive("historico/cv.pdf")).thenReturn(false);
        when(supabase.obtenerCv("historico/cv.pdf")).thenReturn(new byte[]{2});

        assertEquals("drive:abc|cv.pdf", service.subirCv(1L, "Ana", file));
        assertArrayEquals(new byte[]{1}, service.obtenerCvPostulacion("drive:abc|cv.pdf"));
        assertArrayEquals(new byte[]{2}, service.obtenerCv("historico/cv.pdf"));
        verify(drive).subirCv("candidatos", 1L, "Ana", file);
        verify(supabase).obtenerCv("historico/cv.pdf");
    }
}
