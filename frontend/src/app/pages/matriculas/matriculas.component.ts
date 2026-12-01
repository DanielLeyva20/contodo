import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';

import { Carrera, Periodo, Promotor, Sede } from '../../models/catalogos';
import { Estudiante } from '../../models/estudiante';
import { Matricula } from '../../models/matricula';
import { CatalogoService } from '../../services/catalogo.service';
import { EstudianteService } from '../../services/estudiante.service';
import { MatriculaService } from '../../services/matricula.service';

/**
 * PANTALLA DE MATRÍCULAS: la tabla con llaves foráneas (relaciones).
 * Muestra cómo se usan los DESPLEGABLES: cada uno se llena con los datos de otra tabla y al guardar
 * se envía solo el id elegido.
 *
 * CÓMO ADAPTARLA: un desplegable (control del form + lista signal + método del CatalogoService)
 * por cada llave foránea de la tabla del caso.
 */
@Component({
  selector: 'app-matriculas',
  imports: [ReactiveFormsModule],
  templateUrl: './matriculas.component.html',
})
export class MatriculasComponent implements OnInit {
  private matriculaService = inject(MatriculaService);
  private estudianteService = inject(EstudianteService);
  private catalogo = inject(CatalogoService);
  private fb = inject(FormBuilder);

  matriculas = signal<Matricula[]>([]);
  vista = signal<'activas' | 'eliminadas'>('activas');
  mensaje = signal<{ tipo: 'ok' | 'error'; texto: string } | null>(null);

  // Las opciones de cada desplegable (se cargan una vez al abrir la pantalla)
  estudiantes = signal<Estudiante[]>([]);
  carreras = signal<Carrera[]>([]);
  periodos = signal<Periodo[]>([]);
  promotores = signal<Promotor[]>([]);
  sedes = signal<Sede[]>([]);

  // 0 = "Seleccione...": Validators.min(1) obliga a elegir una opción real
  form = this.fb.nonNullable.group({
    estudianteId: [0, Validators.min(1)],
    carreraId: [0, Validators.min(1)],
    periodoId: [0, Validators.min(1)],
    promotorId: [0, Validators.min(1)],
    sedeId: [0, Validators.min(1)],
  });

  ngOnInit(): void {
    // forkJoin lanza las 5 consultas a la vez y responde cuando todas terminaron
    forkJoin({
      estudiantes: this.estudianteService.listar(),
      carreras: this.catalogo.carreras(),
      periodos: this.catalogo.periodos(),
      promotores: this.catalogo.promotores(),
      sedes: this.catalogo.sedes(),
    }).subscribe({
      next: (datos) => {
        this.estudiantes.set(datos.estudiantes);
        this.carreras.set(datos.carreras);
        this.periodos.set(datos.periodos);
        this.promotores.set(datos.promotores);
        this.sedes.set(datos.sedes);
      },
      error: (e) => this.mostrarError(e, 'cargar las opciones'),
    });
    this.cargar();
  }

  // ---------- LISTAR ----------
  cargar(): void {
    const peticion =
      this.vista() === 'activas' ? this.matriculaService.listar() : this.matriculaService.listarEliminadas();
    peticion.subscribe({
      next: (datos) => this.matriculas.set(datos),
      error: (e) => this.mostrarError(e, 'cargar las matrículas'),
    });
  }

  cambiarVista(vista: 'activas' | 'eliminadas'): void {
    this.vista.set(vista);
    this.cargar();
  }

  // ---------- REGISTRAR ----------
  guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    // Cada relación se envía como objeto con solo su id
    this.matriculaService
      .crear({
        estudiante: { id: v.estudianteId },
        carrera: { id: v.carreraId },
        periodo: { id: v.periodoId },
        promotor: { id: v.promotorId },
        sede: { id: v.sedeId },
      })
      .subscribe({
        next: () => {
          this.mostrarOk('Matrícula registrada.');
          this.form.reset();
          this.cargar();
        },
        error: (e) => this.mostrarError(e, 'registrar la matrícula'),
      });
  }

  // ---------- ELIMINAR Y RESTAURAR (lógico) ----------
  eliminar(matricula: Matricula): void {
    if (!confirm('¿Eliminar esta matrícula?')) {
      return;
    }
    this.matriculaService.eliminar(matricula.id!).subscribe({
      next: () => {
        this.mostrarOk('Matrícula eliminada. Puedes restaurarla en la pestaña "Eliminadas".');
        this.cargar();
      },
      error: (e) => this.mostrarError(e, 'eliminar'),
    });
  }

  restaurar(matricula: Matricula): void {
    this.matriculaService.restaurar(matricula.id!).subscribe({
      next: () => {
        this.mostrarOk('Matrícula restaurada.');
        this.cargar();
      },
      error: (e) => this.mostrarError(e, 'restaurar'),
    });
  }

  // ---------- AYUDAS DE LA PANTALLA ----------
  invalido(campo: 'estudianteId' | 'carreraId' | 'periodoId' | 'promotorId' | 'sedeId'): boolean {
    const control = this.form.controls[campo];
    return control.invalid && (control.touched || control.dirty);
  }

  private mostrarOk(texto: string): void {
    this.mensaje.set({ tipo: 'ok', texto });
  }

  private mostrarError(e: HttpErrorResponse, accion: string): void {
    const texto =
      e.status === 0
        ? 'No hay conexión con el backend.'
        : e.status === 500
          ? `No se pudo ${accion}. ¿El estudiante ya está matriculado en esa carrera y periodo?`
          : `No se pudo ${accion} (error ${e.status}).`;
    this.mensaje.set({ tipo: 'error', texto });
  }
}
