package pe.edu.vallegrande.matriculacloud.service;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import pe.edu.vallegrande.matriculacloud.entity.Estudiante;
import pe.edu.vallegrande.matriculacloud.repository.EstudianteRepository;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * IMPORTAR / EXPORTAR estudiantes: Excel (.xlsx), CSV y PDF.
 *
 * ESTRUCTURA DEL ARCHIVO (en este orden de columnas):
 *   DNI | Correo | Nombres | Apellidos      (fila 1 = encabezado, los datos empiezan en la fila 2)
 *
 * CÓMO ADAPTARLO A OTRA TABLA (caso del examen):
 *   1. Cambia COLUMNAS por los títulos de tu tabla.
 *   2. Cambia las 4 lecturas de columna (c[0], c[1]... / getCell(0), getCell(1)...) por tus campos.
 *   3. Cambia las validaciones y el guardado dentro de procesarFila().
 *   Excel y CSV comparten procesarFila(): la validación se escribe UNA sola vez.
 */
@Service
public class EstudianteArchivoService {

    // Títulos de las columnas. Se usan al exportar (Excel y PDF) y documentan el formato al importar.
    private static final String[] COLUMNAS = {"DNI", "Correo", "Nombres", "Apellidos"};

    @Autowired
    private EstudianteRepository repository;

    // ============================================================
    // IMPORTAR
    // Devuelve {"importados": N, "errores": ["Fila 3: ...", ...]}
    // Una fila mala NO detiene la carga: se anota el error y se sigue con la siguiente.
    // ============================================================

    // ---- Importar desde EXCEL (.xlsx) ----
    public Map<String, Object> importarExcel(MultipartFile archivo) throws IOException {
        List<String> errores = new ArrayList<>();
        int importados = 0;
        DataFormatter formato = new DataFormatter();   // lee cada celda como texto (un DNI numérico no sale como 7200001.0)

        try (Workbook libro = WorkbookFactory.create(archivo.getInputStream())) {
            Sheet hoja = libro.getSheetAt(0);          // primera hoja del libro

            // Fila 0 = encabezado, por eso se empieza en 1
            for (int i = 1; i <= hoja.getLastRowNum(); i++) {
                Row fila = hoja.getRow(i);
                if (fila == null) {
                    continue;                          // fila vacía
                }

                // Columna 0 = DNI, 1 = Correo, 2 = Nombres, 3 = Apellidos
                String dni = formato.formatCellValue(fila.getCell(0)).trim();
                String correo = formato.formatCellValue(fila.getCell(1)).trim();
                String nombres = formato.formatCellValue(fila.getCell(2)).trim();
                String apellidos = formato.formatCellValue(fila.getCell(3)).trim();

                // i + 1 = número de fila tal como la ve el usuario en Excel (empieza en 1)
                if (procesarFila(dni, correo, nombres, apellidos, i + 1, errores)) {
                    importados++;
                }
            }
        }
        return Map.of("importados", importados, "errores", errores);
    }

    // ---- Importar desde CSV (texto plano, sin librerías extra) ----
    // Excel en español guarda los CSV con ";" y otros programas con ",": se aceptan los dos.
    public Map<String, Object> importarCsv(MultipartFile archivo) throws IOException {
        List<String> errores = new ArrayList<>();
        int importados = 0;

        try (BufferedReader lector = new BufferedReader(
                new InputStreamReader(archivo.getInputStream(), StandardCharsets.UTF_8))) {

            lector.readLine();                         // salta la línea del encabezado
            String linea;
            int numeroFila = 1;                        // la línea 1 fue el encabezado
            while ((linea = lector.readLine()) != null) {
                numeroFila++;
                if (linea.isBlank()) {
                    continue;                          // ignora líneas vacías
                }

                // El -1 conserva las columnas vacías del final (por ejemplo "a,b,c," sigue teniendo 4)
                String[] c = linea.split("[,;]", -1);
                if (c.length < 4) {
                    errores.add("Fila " + numeroFila + ": faltan columnas (se esperan 4)");
                    continue;
                }

                // c[0] = DNI, c[1] = Correo, c[2] = Nombres, c[3] = Apellidos
                if (procesarFila(c[0].trim(), c[1].trim(), c[2].trim(), c[3].trim(), numeroFila, errores)) {
                    importados++;
                }
            }
        }
        return Map.of("importados", importados, "errores", errores);
    }

    // ---- Validación y guardado de UNA fila (la usan Excel y CSV) ----
    // Devuelve true si guardó al estudiante; false si anotó un error en la lista.
    // CAMBIAR AL CASO: aquí van las reglas de tu tabla y los setX() de tu entidad.
    private boolean procesarFila(String dni, String correo, String nombres, String apellidos,
                                 int numeroFila, List<String> errores) {
        if (!dni.matches("\\d{8}")) {                              // exactamente 8 dígitos
            errores.add("Fila " + numeroFila + ": el DNI debe tener 8 dígitos");
        } else if (correo.isEmpty() || !correo.contains("@")) {
            errores.add("Fila " + numeroFila + ": correo inválido");
        } else if (nombres.isEmpty() || apellidos.isEmpty()) {
            errores.add("Fila " + numeroFila + ": nombres y apellidos son obligatorios");
        } else if (repository.existsByDni(dni)) {                  // respeta el UNIQUE de la tabla
            errores.add("Fila " + numeroFila + ": el DNI " + dni + " ya existe");
        } else if (repository.existsByCorreo(correo)) {            // respeta el UNIQUE de la tabla
            errores.add("Fila " + numeroFila + ": el correo " + correo + " ya existe");
        } else {
            Estudiante estudiante = new Estudiante();
            estudiante.setDni(dni);
            estudiante.setCorreo(correo);
            estudiante.setNombres(nombres);
            estudiante.setApellidos(apellidos);
            repository.save(estudiante);
            return true;
        }
        return false;
    }

    // ============================================================
    // EXPORTAR
    // Devuelven los bytes del archivo; el Controller los envía como descarga.
    // Solo se exportan los estudiantes activos (deleted_at IS NULL).
    // ============================================================

    // ---- Exportar a EXCEL ----
    public byte[] exportarExcel() throws IOException {
        List<Estudiante> estudiantes = repository.findByDeletedAtIsNull();

        try (Workbook libro = new XSSFWorkbook(); ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            Sheet hoja = libro.createSheet("Estudiantes");     // nombre de la pestaña

            // Fila 0: encabezados
            Row cabecera = hoja.createRow(0);
            for (int c = 0; c < COLUMNAS.length; c++) {
                cabecera.createCell(c).setCellValue(COLUMNAS[c]);
            }

            // Filas siguientes: un estudiante por fila (mismo orden que COLUMNAS)
            int numeroFila = 1;
            for (Estudiante e : estudiantes) {
                Row fila = hoja.createRow(numeroFila++);
                fila.createCell(0).setCellValue(e.getDni());
                fila.createCell(1).setCellValue(e.getCorreo());
                fila.createCell(2).setCellValue(e.getNombres());
                fila.createCell(3).setCellValue(e.getApellidos());
            }

            // Ajusta el ancho de cada columna a su contenido
            for (int c = 0; c < COLUMNAS.length; c++) {
                hoja.autoSizeColumn(c);
            }

            libro.write(salida);
            return salida.toByteArray();
        }
    }

    // ---- Exportar a PDF (OpenPDF) ----
    public byte[] exportarPdf() throws IOException {
        List<Estudiante> estudiantes = repository.findByDeletedAtIsNull();

        try (ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            Document documento = new Document();
            PdfWriter.getInstance(documento, salida);
            documento.open();

            documento.add(new Paragraph("Listado de estudiantes"));    // título del PDF
            documento.add(new Paragraph(" "));                         // línea en blanco

            // Tabla con tantas columnas como títulos (la primera fila son los encabezados)
            PdfPTable tabla = new PdfPTable(COLUMNAS.length);
            tabla.setWidthPercentage(100);
            for (String columna : COLUMNAS) {
                tabla.addCell(columna);
            }
            for (Estudiante e : estudiantes) {
                tabla.addCell(e.getDni());
                tabla.addCell(e.getCorreo());
                tabla.addCell(e.getNombres());
                tabla.addCell(e.getApellidos());
            }
            documento.add(tabla);

            documento.close();
            return salida.toByteArray();
        } catch (DocumentException e) {
            throw new IOException("No se pudo generar el PDF", e);
        }
    }
}
