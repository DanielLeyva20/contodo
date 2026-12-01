/**
 * Descarga un archivo (Blob) que devolvió el backend, con el nombre indicado.
 * Se usa al exportar Excel y PDF: crea un enlace temporal, lo "clica" y lo elimina.
 */
export function descargarArchivo(contenido: Blob, nombre: string): void {
  const url = URL.createObjectURL(contenido);
  const enlace = document.createElement('a');
  enlace.href = url;
  enlace.download = nombre;
  document.body.appendChild(enlace);   // algunos navegadores solo descargan si el enlace está en la página
  enlace.click();
  document.body.removeChild(enlace);
  // La URL se libera un instante después: si se libera enseguida, el navegador puede cancelar la descarga
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}
