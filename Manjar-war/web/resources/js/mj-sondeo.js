/*
 * Actualización automática sin estorbar.
 * Las pantallas del negocio (apartados, comandas...) se refrescan solas con un p:poll. Si el refresco llega mientras
 * alguien teclea un código o abre una lista, la pantalla se vuelve a dibujar y se pierde lo escrito. Por eso el p:poll
 * pregunta primero aquí (onstart): si devuelve false, esa vuelta se salta y se intenta en la siguiente.
 */
window.mjSondeo = (function () {
    'use strict';

    function enCampo(contenedor) {
        var el = document.activeElement;
        if (!el || !contenedor || !contenedor.contains(el)) {
            return false;
        }
        var etiqueta = (el.tagName || '').toLowerCase();
        return etiqueta === 'input' || etiqueta === 'textarea' || etiqueta === 'select';
    }

    function listaAbierta() {
        return !!(window.jQuery && window.jQuery('.ui-selectonemenu-panel:visible').length);
    }

    return {
        /** true si se puede refrescar ya; false si hay alguien escribiendo (o con una lista abierta) dentro del contenedor. */
        puede: function (idContenedor) {
            var contenedor = document.getElementById(idContenedor);
            return !(enCampo(contenedor) || listaAbierta());
        }
    };
}());
