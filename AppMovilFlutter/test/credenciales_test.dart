import 'dart:async';
import 'dart:convert';

import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:provider/provider.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:app_proyecto/config/api_config.dart';
import 'package:app_proyecto/models/usuario.dart';
import 'package:app_proyecto/providers/auth_provider.dart';
import 'package:app_proyecto/providers/fichajes_provider.dart';
import 'package:app_proyecto/providers/solicitudes_provider.dart';
import 'package:app_proyecto/providers/tema_provider.dart';
import 'package:app_proyecto/screens/ajustes/ajustes_screen.dart';
import 'package:app_proyecto/screens/login/login_screen.dart';
import 'package:app_proyecto/screens/perfil/credenciales_screen.dart';
import 'package:app_proyecto/services/api_helper.dart';
import 'package:app_proyecto/services/auth_service.dart';

class _Auth extends AuthProvider {
  Usuario? _usuario = Usuario(
    username: 'docente_prueba',
    rol: RolUsuario.profesor,
  );
  int peticiones = 0;
  String? actual;
  String? nuevoUsername;
  String? nuevaPassword;
  String? error;
  Completer<String?>? pendiente;

  @override
  Usuario? get usuario => _usuario;

  @override
  Future<String?> cambiarCredenciales(
    String passwordActual, {
    String? nuevoUsername,
    String? nuevaPassword,
  }) async {
    peticiones++;
    actual = passwordActual;
    this.nuevoUsername = nuevoUsername;
    this.nuevaPassword = nuevaPassword;
    return pendiente == null ? error : await pendiente!.future;
  }

  @override
  void cerrarSesion() {
    _usuario = null;
    super.cerrarSesion();
  }
}

class _Solicitudes extends SolicitudesProvider {
  int limpiezas = 0;

  @override
  void limpiar() {
    limpiezas++;
    super.limpiar();
  }
}

void main() {
  setUp(() {
    SharedPreferences.setMockInitialValues({});
    ApiConfig.urlBase = 'http://servidor-pruebas:8080';
    AuthService.token = 'token-de-prueba';
  });

  tearDown(() => AuthService.token = null);

  Future<void> iniciar(
    WidgetTester tester,
    _Auth auth, {
    _Solicitudes? solicitudes,
    bool desdeAjustes = false,
  }) async {
    tester.view.physicalSize = const Size(400, 900);
    tester.view.devicePixelRatio = 1;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);
    final tema = TemaProvider();
    final fichajes = FichajesProvider();
    final datos = solicitudes ?? _Solicitudes();
    addTearDown(auth.dispose);
    addTearDown(tema.dispose);
    addTearDown(fichajes.dispose);
    addTearDown(datos.dispose);
    await tester.pumpWidget(
      MultiProvider(
        providers: [
          ChangeNotifierProvider<AuthProvider>.value(value: auth),
          ChangeNotifierProvider<FichajesProvider>.value(value: fichajes),
          ChangeNotifierProvider<TemaProvider>.value(value: tema),
          ChangeNotifierProvider<SolicitudesProvider>.value(value: datos),
        ],
        child: MaterialApp(
          home: desdeAjustes
              ? const AjustesScreen()
              : const CredencialesScreen(),
        ),
      ),
    );
    await tester.pumpAndSettle();
  }

  Finder campo(String etiqueta) => find.widgetWithText(TextFormField, etiqueta);

  Future<void> guardar(WidgetTester tester) async {
    final boton = find.byWidgetPredicate((widget) => widget is FilledButton);
    await tester.ensureVisible(boton);
    await tester.tap(boton);
    await tester.pumpAndSettle();
  }

  testWidgets('Ajustes abre el formulario con el usuario actual', (
    tester,
  ) async {
    final auth = _Auth();
    await iniciar(tester, auth, desdeAjustes: true);
    await tester.tap(find.text('Usuario y contraseña'));
    await tester.pumpAndSettle();
    expect(find.byType(CredencialesScreen), findsOneWidget);
    expect(
      tester.widget<TextFormField>(campo('Nombre de usuario')).controller!.text,
      'docente_prueba',
    );
    await tester.pageBack();
    await tester.pumpAndSettle();
    expect(auth.peticiones, 0);
    expect(auth.usuario, isNotNull);
  });

  testWidgets('exige contraseña actual y algún cambio antes de enviar', (
    tester,
  ) async {
    final auth = _Auth();
    await iniciar(tester, auth);
    await guardar(tester);
    expect(find.text('Introduce tu contraseña actual.'), findsOneWidget);
    await tester.enterText(campo('Contraseña actual'), 'clave_actual');
    await guardar(tester);
    expect(
      find.text('Cambia el usuario o escribe una nueva contraseña.'),
      findsOneWidget,
    );
    expect(auth.peticiones, 0);
  });

  testWidgets(
    'exige confirmar la nueva contraseña y permite mostrar la actual',
    (tester) async {
      final auth = _Auth();
      await iniciar(tester, auth);
      await tester.enterText(campo('Contraseña actual'), 'clave_actual');
      await tester.tap(find.byTooltip('Mostrar contraseña actual'));
      await tester.pump();
      expect(
        tester
            .widget<TextField>(
              find.descendant(
                of: campo('Contraseña actual'),
                matching: find.byType(TextField),
              ),
            )
            .obscureText,
        isFalse,
      );
      expect(
        tester
            .widget<TextFormField>(campo('Contraseña actual'))
            .controller!
            .text,
        'clave_actual',
      );
      await tester.enterText(campo('Nueva contraseña'), 'clave_nueva');
      await tester.enterText(campo('Repetir nueva contraseña'), 'otra');
      await guardar(tester);
      expect(find.text('Las contraseñas nuevas no coinciden.'), findsOneWidget);
      expect(auth.peticiones, 0);
    },
  );

  testWidgets('valida username y longitud de contraseña en bytes UTF-8', (
    tester,
  ) async {
    final auth = _Auth();
    await iniciar(tester, auth);
    await tester.enterText(campo('Contraseña actual'), 'clave_actual');
    await tester.enterText(campo('Nombre de usuario'), '   ');
    await tester.enterText(
      campo('Nueva contraseña'),
      List.filled(37, 'é').join(),
    );
    await guardar(tester);
    expect(find.text('Escribe un nombre de usuario.'), findsOneWidget);
    expect(
      find.text('La contraseña no puede superar 72 bytes en UTF-8.'),
      findsOneWidget,
    );
    expect(auth.peticiones, 0);
  });

  testWidgets(
    'cambiar solo username omite la nueva contraseña y limpia la sesión',
    (tester) async {
      final auth = _Auth();
      final solicitudes = _Solicitudes();
      await iniciar(tester, auth, solicitudes: solicitudes);
      await tester.enterText(campo('Contraseña actual'), 'clave_actual');
      await tester.enterText(campo('Nombre de usuario'), '  otro_docente  ');
      await guardar(tester);
      expect(auth.actual, 'clave_actual');
      expect(auth.nuevoUsername, 'otro_docente');
      expect(auth.nuevaPassword, isNull);
      expect(auth.peticiones, 1);
      expect(auth.usuario, isNull);
      expect(AuthService.token, isNull);
      expect(solicitudes.limpiezas, 1);
      expect(find.byType(LoginScreen), findsOneWidget);
      expect(
        Navigator.of(tester.element(find.byType(LoginScreen))).canPop(),
        isFalse,
      );
      expect(
        find.text('Credenciales actualizadas. Inicia sesión de nuevo.'),
        findsOneWidget,
      );
      expect(tester.takeException(), isNull);
    },
  );

  testWidgets('cambiar solo password conserva sus espacios y omite username', (
    tester,
  ) async {
    final auth = _Auth();
    await iniciar(tester, auth);
    await tester.enterText(campo('Contraseña actual'), ' clave_actual ');
    await tester.enterText(campo('Nueva contraseña'), ' clave_nueva ');
    await tester.enterText(campo('Repetir nueva contraseña'), ' clave_nueva ');
    await guardar(tester);
    expect(auth.actual, ' clave_actual ');
    expect(auth.nuevaPassword, ' clave_nueva ');
    expect(auth.nuevoUsername, isNull);
    expect(find.byType(LoginScreen), findsOneWidget);
  });

  testWidgets('un error del servidor conserva la sesión y permite reintentar', (
    tester,
  ) async {
    final auth = _Auth()..error = 'Ese nombre de usuario ya está en uso.';
    await iniciar(tester, auth);
    await tester.enterText(campo('Contraseña actual'), 'clave_actual');
    await tester.enterText(campo('Nombre de usuario'), 'otro_docente');
    await guardar(tester);
    expect(find.text('Ese nombre de usuario ya está en uso.'), findsOneWidget);
    expect(auth.usuario, isNotNull);
    expect(AuthService.token, 'token-de-prueba');
    expect(
      tester.widget<TextFormField>(campo('Contraseña actual')).controller!.text,
      isEmpty,
    );
    expect(
      tester.widget<TextFormField>(campo('Nombre de usuario')).controller!.text,
      'otro_docente',
    );
    auth.error = null;
    await tester.enterText(campo('Contraseña actual'), 'clave_actual');
    await guardar(tester);
    expect(auth.peticiones, 2);
    expect(find.byType(LoginScreen), findsOneWidget);
  });

  testWidgets(
    'mientras guarda bloquea envíos repetidos y la salida del formulario',
    (tester) async {
      final auth = _Auth()..pendiente = Completer<String?>();
      await iniciar(tester, auth);
      await tester.enterText(campo('Contraseña actual'), 'clave_actual');
      await tester.enterText(campo('Nombre de usuario'), 'otro_docente');
      final boton = find.byWidgetPredicate((widget) => widget is FilledButton);
      await tester.ensureVisible(boton);
      await tester.tap(boton);
      await tester.pump();
      expect(auth.peticiones, 1);
      expect(tester.widget<FilledButton>(boton).onPressed, isNull);
      expect(
        tester.widget<TextFormField>(campo('Nombre de usuario')).enabled,
        isFalse,
      );
      expect(
        tester.widget<PopScope>(find.byType(PopScope).first).canPop,
        isFalse,
      );
      auth.pendiente!.complete('No se puede conectar con el servidor.');
      await tester.pumpAndSettle();
      expect(
        find.text('No se puede conectar con el servidor.'),
        findsOneWidget,
      );
      expect(auth.usuario, isNotNull);
      expect(auth.peticiones, 1);
    },
  );

  test(
    'el servicio envía PUT autenticado y omite campos no modificados',
    () async {
      await http.runWithClient(
        () async {
          await AuthService.cambiarCredenciales(
            'clave_actual',
            nuevoUsername: 'otro_docente',
          );
        },
        () => MockClient((peticion) async {
          expect(peticion.method, 'PUT');
          expect(
            peticion.url.toString(),
            'http://servidor-pruebas:8080/api/auth/credenciales',
          );
          expect(peticion.headers['Authorization'], 'Bearer token-de-prueba');
          expect(jsonDecode(peticion.body), {
            'passwordActual': 'clave_actual',
            'nuevoUsername': 'otro_docente',
          });
          return http.Response('', 204);
        }),
      );
    },
  );

  test('el servicio puede cambiar ambos campos y conserva contraseñas literalmente', () async {
    await http.runWithClient(
      () async {
        await AuthService.cambiarCredenciales(
          ' clave_actual ',
          nuevoUsername: 'otro_docente',
          nuevaPassword: ' clave_nueva ',
        );
      },
      () => MockClient((peticion) async {
        expect(jsonDecode(peticion.body), {
          'passwordActual': ' clave_actual ',
          'nuevoUsername': 'otro_docente',
          'nuevaPassword': ' clave_nueva ',
        });
        return http.Response('', 204);
      }),
    );
  });

  test(
    'el proveedor conserva la sesión y muestra el error 409 de la API',
    () async {
      final auth = AuthProvider();
      addTearDown(auth.dispose);
      final error = await http.runWithClient(
        () =>
            auth.cambiarCredenciales('clave_actual', nuevoUsername: 'ocupado'),
        () => MockClient((_) async {
          return http.Response(
            jsonEncode({
              'status': 409,
              'message': 'Ese nombre de usuario ya está en uso.',
            }),
            409,
            headers: {'content-type': 'application/json; charset=utf-8'},
          );
        }),
      );
      expect(error, 'Ese nombre de usuario ya está en uso.');
      expect(AuthService.token, 'token-de-prueba');
    },
  );

  test('el servicio traduce fallos de conexión sin cerrar la sesión', () async {
    await http.runWithClient(
      () async {
        await expectLater(
          AuthService.cambiarCredenciales(
            'clave_actual',
            nuevaPassword: 'otra',
          ),
          throwsA(
            isA<ApiException>().having(
              (e) => e.mensaje,
              'mensaje',
              'No se puede conectar con el servidor.',
            ),
          ),
        );
      },
      () =>
          MockClient((_) async => throw http.ClientException('Fallo simulado')),
    );
    expect(AuthService.token, 'token-de-prueba');
  });
}
