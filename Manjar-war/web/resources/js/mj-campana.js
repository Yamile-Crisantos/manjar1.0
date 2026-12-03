/*
 * La campanita de avisos del cliente (fragmento campana.xhtml).
 *   - Se abre y se cierra sin pedirle nada al servidor; el estado "abierto" vive en la capa .mj-campana, que la
 *     actualización automática no vuelve a dibujar, así que no se cierra sola mientras se lee.
 *   - Un toque fuera, la tecla Esc o la equis la cierran; Esc devuelve el foco a la campanita.
 *   - "Ver anteriores" conserva su estado entre una actualización y otra.
 *   - En la pantalla de apartar, "Ver mis pedidos" solo cambia de pestaña (sin recargar la página).
 * Todo se maneja por delegación de eventos: los botones se vuelven a dibujar con cada actualización (AJAX).
 */
var mjCampana = (function () {
    function raiz() {
        return document.querySelector('.mj-campana');
    }

    function abierta() {
        var r = raiz();
        return !!r && r.classList.contains('abierto');
    }

    /** Vuelve a aplicar lo que el servidor no sabe: aria-expanded y si "anteriores" estaba abierto. */
    function sincronizar() {
        var r = raiz();
        if (!r) {
            return;
        }
        var b = r.querySelector('.mj-campana-btn');
        if (b) {
            b.setAttribute('aria-expanded', r.classList.contains('abierto') ? 'true' : 'false');
        }
        var d = r.querySelector('.mj-campana-ant');
        if (d) {
            d.open = r.getAttribute('data-ant') === '1';
        }
    }

    function abrir() {
        var r = raiz();
        if (r) {
            r.classList.add('abierto');
            sincronizar();
        }
    }

    function cerrar(devolverFoco) {
        var r = raiz();
        if (r && r.classList.contains('abierto')) {
            r.classList.remove('abierto');
            sincronizar();
            var b = r.querySelector('.mj-campana-btn');
            if (devolverFoco && b) {
                b.focus();
            }
        }
    }

    function alternar() {
        if (abierta()) {
            cerrar(false);
        } else {
            abrir();
        }
    }

    document.addEventListener('click', function (e) {
        var t = e.target;
        if (!t || !t.closest) {
            return;
        }
        if (t.closest('.mj-campana-btn')) {
            alternar();
            return;
        }
        if (t.closest('.mj-campana-cerrar') || t.closest('.mj-campana-fondo')) {
            cerrar(true);
            return;
        }
        var ver = t.closest('.mj-campana-ver');
        if (ver && window.mjPos && document.getElementById('mjPos')) {
            // Ya estamos en la pantalla de apartar: basta con cambiar de pestaña
            e.preventDefault();
            cerrar(false);
            window.mjPos.mostrar(ver.classList.contains('mj-campana-ver-avisos') ? 'avisos' : 'estado');
            return;
        }
        // Un toque fuera de la campanita la cierra
        if (abierta() && !t.closest('.mj-campana') && !t.closest('.ui-growl, .ui-dialog, .ui-widget-overlay')) {
            cerrar(false);
        }
    });

    document.addEventListener('keydown', function (e) {
        if (e.key === 'Escape' && abierta()) {
            cerrar(true);
        }
    });

    // "Ver anteriores": el evento toggle no sube por el árbol, por eso se escucha en la fase de captura
    document.addEventListener('toggle', function (e) {
        var d = e.target;
        var r = raiz();
        if (r && d && d.classList && d.classList.contains('mj-campana-ant')) {
            r.setAttribute('data-ant', d.open ? '1' : '0');
        }
    }, true);

    document.addEventListener('DOMContentLoaded', function () {
        var r = raiz();
        if (!r) {
            return;
        }
        sincronizar();
        new MutationObserver(sincronizar).observe(r, {childList: true, subtree: true});
    });

    return {abierta: abierta, cerrar: cerrar};
})();
