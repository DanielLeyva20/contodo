package pe.edu.vallegrande.matriculacloud.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import pe.edu.vallegrande.matriculacloud.service.EstudianteArchivoService;

import java.io.IOException;
import java.util.Map;

/**
 * ENDPOINTS de importar y exportar estudiantes (la lógica está en EstudianteArchivoService).
 *
 *   POST /api/estudiantes/importar        -> sube un Excel (.xlsx)
 *   POST /api/estudiantes/importar/csv    -> sube un CSV
 *   GET  /api/estudiantes/exportar/excel  -> descarga estudiantes.xlsx
 *   GET  /api/estudiantes/exportar/pdf    -> descarga estudiantes.pdf
 *
 * Comparte la ruta base con EstudianteController sin chocar: las subrutas son distintas.
 * CAMBIAR AL CASO: la ruta base y el service que se llama.
 */
@RestController
@RequestMapping("/api/estudiantes")
public class EstudianteArchivoController {

    @Autowired
    private EstudianteArchivoService service;

    // Subir archivo: consumes = multipart/form-data. En Swagger aparece el botón "Choose File".
    // @RequestParam("archivo") = nombre del campo del formulario donde viaja el archivo.
    @PostMapping(value = "/importar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> importarExcel(@RequestParam("archivo") MultipartFile archivo) throws IOException {
        return service.importarExcel(archivo);
    }

    @PostMapping(value = "/importar/csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> importarCsv(@RequestParam("archivo") MultipartFile archivo) throws IOException {
        return service.importarCsv(archivo);
    }

    // Descargar archivo: se devuelve el contenido (byte[]) con su tipo. Swagger y Postman muestran el botón de descarga.
    //
    // OJO: aquí NO se envía la cabecera Content-Disposition a propósito. Chrome la trata como "descarga" y, cuando
    // el frontend pide el PDF con fetch/XHR, le entrega una respuesta 204 VACÍA (el archivo no llega a Angular).
    // Sin esa cabecera llega completo; el nombre del archivo lo pone el frontend (utils/descarga.ts).
    @GetMapping("/exportar/excel")
    public ResponseEntity<byte[]> exportarExcel() throws IOException {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(service.exportarExcel());
    }

    @GetMapping("/exportar/pdf")
    public ResponseEntity<byte[]> exportarPdf() throws IOException {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .body(service.exportarPdf());
    }
}
