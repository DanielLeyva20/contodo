import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { Estudiante, ResultadoImportacion } from '../../models/estudiante';
import { EstudianteService } from '../../services/estudiante.service';
import { descargarArchivo } from '../../utils/descarga';

/**
 * PANTALLA DE ESTUDIANTES: listar, registrar, editar, eliminar (lógico), restaurar, importar y exportar.
 * Es la plantilla para cualquier tabla del caso.
 *
 * CÓMO ADAPTARLA A OTRA TABLA:
 *   1. Cambia el modelo y el service (Estudiante -> el tuyo).
 *   2. En "form" deja un control por cada campo, con sus validaciones.
 *   3. En el .html cambia las columnas de la tabla y los campos del formulario.
 *
 * "signal" = una variable que, cuando cambia, actualiza la pantalla sola (se lee con (): estudiantes()).
 */
@Component({
  selector: 'app-estudiantes',
  imports: [ReactiveFormsModule],
  templateUrl: './estudiantes.component.html',
})
export class EstudiantesComponent implements OnInit {
  private servicio = inject(EstudianteService);
  private fb = inject(FormBuilder);

  estudiantes = signal<Estudiante[]>([]);                    // filas de la tabla
  vista = signal<'activos' | 'eliminados'>('activos');       // qué pestaña se ve
  editandoId = signal<number | null>(null);                  // null = registrando; con número = editando ese id
  mensaje = signal<{ tipo: 'ok' | 'error'; texto: string } | null>(null);
  resultadoImportacion = signal<ResultadoImportacion | null>(null);

  // VALIDACIÓN DE CAMPOS: obligatorio, formato y largo máximo (igual que las restricciones de la base).
  form = this.fb.nonNullable.group({
    dni: ['', [Validators.required, Validators.pattern(/^\d{8}$/)]],           // exactamente 8 dígitos
    correo: ['', [Validators.required, Validators.email, Validators.maxLength(100)]],
    nombres: ['', [Validators.required, Validators.maxLength(100)]],
    apellidos: ['', [Validators.required, Validators.maxLength(100)]],
  });

  ngOnInit(): void {
    this.cargar();
  }

  // ---------- LISTAR ----------
  cargar(): void {
    const peticion = this.vista() === 'activos' ? this.servicio.listar() : this.servicio.listarEliminados();
    peticion.subscribe({
      next: (datos) => this.estudiantes.set(datos),
      error: (e) => this.mostrarError(e, 'cargar los estudiantes'),
    });
  }

  cambiarVista(vista: 'activos' | 'eliminados'): void {
    this.vista.set(vista);
    this.cargar();
  }

  // ---------- REGISTRAR Y EDITAR ----------
  guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();         // muestra los mensajes de error de todos los campos
      return;
    }
    const datos = this.form.getRawValue();  // getRawValue incluye el dni aunque esté deshabilitado al editar
    const id = this.editandoId();
    const peticion = id === null ? this.servicio.crear(datos) : this.servicio.actualizar(id, datos);

    peticion.subscribe({
      next: () => {
        this.mostrarOk(id === null ? 'Estudiante registrado.' : 'Estudiante actualizado.');
        this.cancelar();
        this.cargar();
      },
      error: (e) => this.mostrarError(e, id === null ? 'registrar' : 'actualizar'),
    });
  }

  editar(estudiante: Estudiante): void {
    this.editandoId.set(estudiante.id ?? null);
    this.form.patchValue(estudiante);        // carga los datos en el formulario
    this.form.controls.dni.disable();        // el DNI no se cambia (el backend tampoco lo actualiza)
    this.mensaje.set(null);
  }

  cancelar(): void {
    this.form.reset();
    this.form.controls.dni.enable();
    this.editandoId.set(null);
  }

  // ---------- ELIMINAR Y RESTAURAR (lógico) ----------
  eliminar(estudiante: Estudiante): void {
    if (!confirm(`¿Eliminar a ${estudiante.nombres} ${estudiante.apellidos}?`)) {
      return;
    }
    this.servicio.eliminar(estudiante.id!).subscribe({
      next: () => {
        this.mostrarOk('Estudiante eliminado. Puedes restaurarlo en la pestaña "Eliminados".');
        this.cargar();
      },
      error: (e) => this.mostrarError(e, 'eliminar'),
    });
  }

  restaurar(estudiante: Estudiante): void {
    this.servicio.restaurar(estudiante.id!).subscribe({
      next: () => {
        this.mostrarOk('Estudiante restaurado.');
        this.cargar();
      },
      error: (e) => this.mostrarError(e, 'restaurar'),
    });
  }

  // ---------- IMPORTAR (CSV o Excel) ----------
  importar(evento: Event): void {
    const entrada = evento.target as HTMLInputElement;
    const archivo = entrada.files?.[0];
    if (!archivo) {
      return;
    }
    this.servicio.importar(archivo).subscribe({
      next: (resultado) => {
        this.resultadoImportacion.set(resultado);
        this.mostrarOk(`Importación terminada: ${resultado.importados} registro(s) nuevos.`);
        this.cargar();
      },
      error: (e) => this.mostrarError(e, 'importar el archivo'),
    });
    entrada.value = '';                      // permite elegir el mismo archivo otra vez
  }

  // ---------- EXPORTAR (Excel o PDF) ----------
  exportar(tipo: 'excel' | 'pdf'): void {
    this.servicio.exportar(tipo).subscribe({
      next: (archivo) => descargarArchivo(archivo, tipo === 'excel' ? 'estudiantes.xlsx' : 'estudiantes.pdf'),
      error: (e) => this.mostrarError(e, 'exportar'),
    });
  }

  // ---------- AYUDAS DE LA PANTALLA ----------
  // true si el campo se tocó y no cumple las validaciones (para mostrar su mensaje de error)
  invalido(campo: 'dni' | 'correo' | 'nombres' | 'apellidos'): boolean {
    const control = this.form.controls[campo];
    return control.invalid && (control.touched || control.dirty);
  }

  private mostrarOk(texto: string): void {
    this.mensaje.set({ tipo: 'ok', texto });
  }

  // El backend responde 500 cuando SQL Server rechaza el dato (UNIQUE, FK, CHECK...)
  private mostrarError(e: HttpErrorResponse, accion: string): void {
    const texto =
      e.status === 0
        ? 'No hay conexión con el backend.'
        : e.status === 500
          ? `No se pudo ${accion}. Revisa que el DNI y el correo no estén repetidos.`
          : `No se pudo ${accion} (error ${e.status}).`;
    this.mensaje.set({ tipo: 'error', texto });
  }
}
