import 'package:http/http.dart' as http;
import 'package:app_proyecto/config/api_config.dart';
import 'package:app_proyecto/models/fichaje.dart';
import 'package:app_proyecto/services/api_helper.dart';

class FichajesService {
  static Future<Fichaje?> obtenerActual() async {
    final respuesta = await enviar(
      http.get(
        ApiConfig.url('${ApiConfig.fichajes}/actual'),
        headers: cabeceras(),
      ),
    );
    final json = leerRespuesta(respuesta);
    return json['fichado'] == true ? Fichaje.fromJson(json['fichaje']) : null;
  }

  static Future<Fichaje> entrar() => _registrar('entrada');

  static Future<Fichaje> salir() => _registrar('salida');

  static Future<Fichaje> _registrar(String accion) async {
    // La API obtiene el profesor del token y pone la hora. No se envían esos datos.
    final respuesta = await enviar(
      http.post(
        ApiConfig.url('${ApiConfig.fichajes}/$accion'),
        headers: cabeceras(),
      ),
    );
    return Fichaje.fromJson(leerRespuesta(respuesta));
  }
}
