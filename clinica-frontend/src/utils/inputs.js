/**
 * Evita que la rueda del ratón o el trackpad cambien el valor de un <input type="number">
 * mientras tiene el foco (se desenfoca y la página sigue desplazándose con normalidad).
 * El valor solo cambia con los botones del propio campo o escribiendo con el teclado.
 */
export const blurOnWheel = (e) => e.currentTarget.blur();
