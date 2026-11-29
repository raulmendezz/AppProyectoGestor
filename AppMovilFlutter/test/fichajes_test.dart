import 'dart:async';
import 'dart:convert';

import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:intl/date_symbol_data_local.dart';
import 'package:provider/provider.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:app_proyecto/config/api_config.dart';
import 'package:app_proyecto/models/estado_carga.dart';
import 'package:app_proyecto/models/fichaje.dart';
import 'package:app_proyecto/models/usuario.dart';
import 'package:app_proyecto/providers/auth_provider.dart';
import 'package:app_proyecto/providers/fichajes_provider.dart';
import 'package:app_proyecto/providers/solicitudes_provider.dart';
import 'package:app_proyecto/providers/tema_provider.dart';
import 'package:app_proyecto/screens/menu/menu_screen.dart';
import 'package:app_proyecto/services/auth_service.dart';
import 'package:app_proyecto/services/fichajes_service.dart';
import 'package:app_proyecto/widgets/common/panel_inicio.dart';

final _entrada = {
  'idFichaje': 7,
  'entrada': '2026-12-04T08:00:00Z',
  'salida': null,
};

class _Auth extends AuthProvider {
  _Auth(this.rol);
  final RolUsuario rol;

  @override
  Usuario get usuario => Usuario(username: 'docente_prueba', rol: rol);
}

class _Fichajes extends FichajesProvider {
  Fichaje? registro;
  EstadoCarga carga = EstadoCarga.ok;
  int cargas = 0;
  int cambios = 0;
  bool ocupado = false;
  Completer<String?>? pendiente;
  String error = 'No se puede conectar con el servidor.';

  @override
  Fichaje? get actual => registro;
  @override
  bool get fichado => registro != null;
  @override
  EstadoCarga get estado => carga;
  @override
  bool get guardando => ocupado;
  @override
  String get mensajeError => error;

  @override
  Future<void> cargar() async {
    cargas++;
    carga = EstadoCarga.ok;
    notifyListeners();
  }

  @override
  Future<String?> cambiar() async {
    cambios++;
    ocupado = true;
    notifyListeners();
    final fallo = pendiente == null ? null : await pendiente!.future;
    ocupado = false;
    if (fallo == null) {
      registro = registro == null ? Fichaje.fromJson(_entrada) : null;
    } else {
      error = fallo;
      carga = EstadoCarga.error;
    }
    notifyListeners();
    return fallo;
  }
}

void main() {
  setUpAll(() => initializeDateFormatting('es'));
  setUp(() {
    SharedPreferences.setMockInitialValues({});
    ApiConfig.urlBase = 'http://servidor-pruebas:8080';
    AuthService.token = 'token-de-prueba';
  });
  tearDown(() => AuthService.token = null);

  Future<void> iniciar(
    WidgetTester tester,
    _Fichajes fichajes, {
    RolUsuario rol = RolUsuario.profesor,
    bool menuCompleto = false,
    Size tamano = const Size(400, 800),
  }) async {
    tester.view.physicalSize = tamano;
    tester.view.devicePixelRatio = 1;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);
    final auth = _Auth(rol);
    final tema = TemaProvider();
    final solicitudes = SolicitudesProvider();
    addTearDown(auth.dispose);
    addTearDown(tema.dispose);
    addTearDown(fichajes.dispose);
    addTearDown(solicitudes.dispose);
    await tester.pumpWidget(
      MultiProvider(
        providers: [
          ChangeNotifierProvider<AuthProvider>.value(value: auth),
          ChangeNotifierProvider<FichajesProvider>.value(value: fichajes),
          ChangeNotifierProvider<TemaProvider>.value(value: tema),
          ChangeNotifierProvider<SolicitudesProvider>.value(value: solicitudes),
        ],
        child: MaterialApp(
          home: menuCompleto
              ? const MenuScreen()
              : const Scaffold(
                  body: SingleChildScrollView(child: PanelInicio()),
                ),
        ),
      ),
    );
    await tester.pumpAndSettle();
    addTearDown(() => tester.pumpWidget(const SizedBox.shrink()));
  }

  Finder botonFichaje() =>
      find.byWidgetPredicate((widget) => widget is FilledButton);

  testWidgets(
    'Inicio conserva el saludo, muestra reloj y consulta el fichaje',
    (tester) async {
      final fichajes = _Fichajes();
      await iniciar(tester, fichajes, menuCompleto: true);
      expect(find.text('Hola, docente_prueba'), findsOneWidget);
      expect(
        find.textContaining(RegExp(r'^\d{2}:\d{2}:\d{2}$')),
        findsOneWidget,
      );
      expect(find.text('Fichar'), findsOneWidget);
      expect(fichajes.cargas, 1);
      expect(tester.takeException(), isNull);
    },
  );

  testWidgets(
    'fichar cambia a desfichar y la salida vuelve al estado inicial',
    (tester) async {
      final fichajes = _Fichajes();
      await iniciar(tester, fichajes);
      await tester.tap(botonFichaje());
      await tester.pumpAndSettle();
      expect(find.text('Desfichar'), findsOneWidget);
      expect(find.text('Entrada registrada.'), findsOneWidget);
      await tester.tap(botonFichaje());
      await tester.pumpAndSettle();
      expect(find.text('Fichar'), findsOneWidget);
      expect(fichajes.cambios, 2);
      expect(fichajes.registro, isNull);
    },
  );

  testWidgets(
    'una sesión nueva muestra el fichaje abierto que devuelve el servidor',
    (tester) async {
      final fichajes = _Fichajes()..registro = Fichaje.fromJson(_entrada);
      await iniciar(tester, fichajes);
      expect(find.text('Desfichar'), findsOneWidget);
      expect(find.textContaining('Entrada:'), findsOneWidget);
      expect(fichajes.cargas, 1);
      expect(fichajes.cambios, 0);
    },
  );

  testWidgets('el administrador tiene reloj y no tiene botón de fichaje', (
    tester,
  ) async {
    final fichajes = _Fichajes();
    await iniciar(tester, fichajes, rol: RolUsuario.admin);
    expect(find.textContaining(RegExp(r'^\d{2}:\d{2}:\d{2}$')), findsOneWidget);
    expect(botonFichaje(), findsNothing);
    expect(find.byTooltip('Actualizar fichaje'), findsNothing);
    expect(fichajes.cargas, 0);
  });

  testWidgets('un error bloquea nuevos envíos hasta actualizar el estado', (
    tester,
  ) async {
    final fichajes = _Fichajes()..pendiente = Completer<String?>();
    await iniciar(tester, fichajes);
    await tester.tap(botonFichaje());
    await tester.pump();
    expect(tester.widget<FilledButton>(botonFichaje()).onPressed, isNull);
    expect(fichajes.cambios, 1);
    fichajes.pendiente!.complete('No se puede conectar con el servidor.');
    await tester.pumpAndSettle();
    expect(find.text('No se puede conectar con el servidor.'), findsOneWidget);
    expect(tester.widget<FilledButton>(botonFichaje()).onPressed, isNull);
    await tester.tap(find.byTooltip('Actualizar fichaje'));
    await tester.pumpAndSettle();
    expect(fichajes.cargas, 2);
    expect(tester.widget<FilledButton>(botonFichaje()).onPressed, isNotNull);
  });

  testWidgets('volver desde segundo plano vuelve a consultar la API', (
    tester,
  ) async {
    final fichajes = _Fichajes();
    await iniciar(tester, fichajes);
    tester.binding.handleAppLifecycleStateChanged(AppLifecycleState.inactive);
    tester.binding.handleAppLifecycleStateChanged(AppLifecycleState.paused);
    tester.binding.handleAppLifecycleStateChanged(AppLifecycleState.resumed);
    await tester.pumpAndSettle();
    expect(fichajes.cargas, 2);
    await tester.pump(const Duration(seconds: 2));
    expect(tester.takeException(), isNull);
  });

  testWidgets(
    'Inicio se puede desplazar en una pantalla pequeña sin desbordamientos',
    (tester) async {
      final fichajes = _Fichajes();
      await iniciar(
        tester,
        fichajes,
        menuCompleto: true,
        tamano: const Size(360, 640),
      );
      await tester.scrollUntilVisible(
        find.text('Cerrar sesión'),
        200,
        scrollable: find.byType(Scrollable).first,
      );
      await tester.pumpAndSettle();
      expect(tester.takeException(), isNull);
    },
  );

  test(
    'GET consulta el estado sin enviar identificadores ni datos personales',
    () async {
      await http.runWithClient(
        () async {
          final fichaje = await FichajesService.obtenerActual();
          expect(fichaje!.id, 7);
          expect(fichaje.entrada.isUtc, isTrue);
        },
        () => MockClient((peticion) async {
          expect(peticion.method, 'GET');
          expect(peticion.url.path, '/api/fichajes/actual');
          expect(peticion.url.query, isEmpty);
          expect(peticion.headers['Authorization'], 'Bearer token-de-prueba');
          return http.Response(
            jsonEncode({'fichado': true, 'fichaje': _entrada}),
            200,
          );
        }),
      );
    },
  );

  test(
    'entrada y salida usan rutas distintas y no envían horas ni profesor',
    () async {
      final rutas = <String>[];
      await http.runWithClient(
        () async {
          final entrada = await FichajesService.entrar();
          final salida = await FichajesService.salir();
          expect(entrada.salida, isNull);
          expect(salida.salida, DateTime.parse('2026-12-04T15:00:00Z'));
        },
        () => MockClient((peticion) async {
          rutas.add(peticion.url.path);
          expect(peticion.method, 'POST');
          expect(peticion.body, isEmpty);
          expect(peticion.headers['Authorization'], 'Bearer token-de-prueba');
          final sale = peticion.url.path.endsWith('/salida');
          return http.Response(
            jsonEncode({
              ..._entrada,
              if (sale) 'salida': '2026-12-04T15:00:00Z',
            }),
            sale ? 200 : 201,
          );
        }),
      );
      expect(rutas, ['/api/fichajes/entrada', '/api/fichajes/salida']);
    },
  );

  test(
    'el proveedor alterna únicamente tras respuestas correctas del servidor',
    () async {
      final proveedor = FichajesProvider();
      addTearDown(proveedor.dispose);
      await http.runWithClient(
        () async {
          await proveedor.cargar();
          expect(proveedor.fichado, isFalse);
          expect(await proveedor.cambiar(), isNull);
          expect(proveedor.fichado, isTrue);
          expect(await proveedor.cambiar(), isNull);
          expect(proveedor.fichado, isFalse);
          expect(proveedor.estado, EstadoCarga.ok);
        },
        () => MockClient((peticion) async {
          if (peticion.method == 'GET') {
            return http.Response('{"fichado":false,"fichaje":null}', 200);
          }
          final sale = peticion.url.path.endsWith('/salida');
          return http.Response(
            jsonEncode({
              ..._entrada,
              if (sale) 'salida': '2026-12-04T15:00:00Z',
            }),
            sale ? 200 : 201,
          );
        }),
      );
    },
  );

  test(
    'si se pierde la respuesta se consulta el estado antes de volver a enviar',
    () async {
      final proveedor = FichajesProvider();
      addTearDown(proveedor.dispose);
      int envios = 0;
      await http.runWithClient(
        () async {
          await proveedor.cargar();
          expect(
            await proveedor.cambiar(),
            'No se puede conectar con el servidor.',
          );
          expect(proveedor.estado, EstadoCarga.error);
          await proveedor.cambiar();
          expect(envios, 1);
          await proveedor.cargar();
          expect(proveedor.fichado, isTrue);
          expect(proveedor.actual!.id, 7);
          expect(proveedor.estado, EstadoCarga.ok);
        },
        () => MockClient((peticion) async {
          if (peticion.method == 'POST') {
            envios++;
            throw http.ClientException('Respuesta perdida después de guardar');
          }
          return http.Response(
            jsonEncode({
              'fichado': envios > 0,
              'fichaje': envios > 0 ? _entrada : null,
            }),
            200,
          );
        }),
      );
    },
  );

  test(
    'cerrar sesión ignora una consulta pendiente y limpia el estado local',
    () async {
      final proveedor = FichajesProvider();
      addTearDown(proveedor.dispose);
      final respuesta = Completer<http.Response>();
      await http.runWithClient(() async {
        final pendiente = proveedor.cargar();
        proveedor.limpiar();
        respuesta.complete(
          http.Response(
            jsonEncode({'fichado': true, 'fichaje': _entrada}),
            200,
          ),
        );
        await pendiente;
        expect(proveedor.actual, isNull);
        expect(proveedor.estado, EstadoCarga.vacio);
        expect(proveedor.guardando, isFalse);
      }, () => MockClient((_) => respuesta.future));
    },
  );

  test(
    'cerrar sesión durante un envío no recupera datos de la cuenta anterior',
    () async {
      final proveedor = FichajesProvider();
      addTearDown(proveedor.dispose);
      final respuesta = Completer<http.Response>();
      await http.runWithClient(
        () async {
          await proveedor.cargar();
          final pendiente = proveedor.cambiar();
          proveedor.limpiar();
          respuesta.complete(http.Response(jsonEncode(_entrada), 201));
          await pendiente;
          expect(proveedor.actual, isNull);
          expect(proveedor.estado, EstadoCarga.vacio);
          expect(proveedor.guardando, isFalse);
        },
        () => MockClient(
          (peticion) async => peticion.method == 'GET'
              ? http.Response('{"fichado":false,"fichaje":null}', 200)
              : respuesta.future,
        ),
      );
    },
  );

  test(
    'dos proveedores nuevos recuperan el mismo fichaje guardado por la API',
    () async {
      final primero = FichajesProvider();
      final segundo = FichajesProvider();
      addTearDown(primero.dispose);
      addTearDown(segundo.dispose);
      await http.runWithClient(
        () async {
          await primero.cargar();
          primero.limpiar();
          await segundo.cargar();
          expect(segundo.actual!.id, 7);
          expect(segundo.fichado, isTrue);
        },
        () => MockClient(
          (_) async => http.Response(
            jsonEncode({'fichado': true, 'fichaje': _entrada}),
            200,
          ),
        ),
      );
    },
  );
}
