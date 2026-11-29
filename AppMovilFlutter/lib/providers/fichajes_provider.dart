import 'package:flutter/material.dart';
import 'package:app_proyecto/models/estado_carga.dart';
import 'package:app_proyecto/models/fichaje.dart';
import 'package:app_proyecto/services/fichajes_service.dart';

class FichajesProvider extends ChangeNotifier {
  Fichaje? _actual;
  EstadoCarga _estado = EstadoCarga.vacio;
  bool _guardando = false;
  String _mensajeError = '';
  int _revision = 0;

  Fichaje? get actual => _actual;
  bool get fichado => _actual != null;
  EstadoCarga get estado => _estado;
  bool get guardando => _guardando;
  String get mensajeError => _mensajeError;

  Future<void> cargar() async {
    if (_guardando || _estado == EstadoCarga.cargando) return;
    final revision = _revision;
    _estado = EstadoCarga.cargando;
    _mensajeError = '';
    notifyListeners();
    try {
      final actual = await FichajesService.obtenerActual();
      if (revision != _revision) return;
      _actual = actual;
      _estado = EstadoCarga.ok;
    } catch (e) {
      if (revision != _revision) return;
      _mensajeError = e.toString();
      _estado = EstadoCarga.error;
    }
    notifyListeners();
  }

  Future<String?> cambiar() async {
    if (_guardando || _estado != EstadoCarga.ok) {
      return 'Actualiza primero el estado del fichaje.';
    }
    final revision = _revision;
    final entrada = !fichado;
    _guardando = true;
    _mensajeError = '';
    notifyListeners();
    String? error;
    try {
      final fichaje = entrada
          ? await FichajesService.entrar()
          : await FichajesService.salir();
      if (revision != _revision) return 'La sesión ha cambiado.';
      _actual = entrada ? fichaje : null;
    } catch (e) {
      if (revision != _revision) return 'La sesión ha cambiado.';
      error = e.toString();
      _mensajeError = error;
      // Tras un fallo de red no sabemos si la API llegó a guardar el fichaje.
      // Se debe consultar el estado antes de permitir otro envío.
      _estado = EstadoCarga.error;
    }
    _guardando = false;
    notifyListeners();
    return error;
  }

  void limpiar() {
    _revision++;
    _actual = null;
    _estado = EstadoCarga.vacio;
    _guardando = false;
    _mensajeError = '';
    notifyListeners();
  }

  @override
  void dispose() {
    _revision++;
    super.dispose();
  }
}
