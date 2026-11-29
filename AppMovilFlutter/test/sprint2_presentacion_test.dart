import 'package:flutter/material.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:intl/date_symbol_data_local.dart';
import 'package:provider/provider.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:app_proyecto/models/models.dart';
import 'package:app_proyecto/providers/auth_provider.dart';
import 'package:app_proyecto/providers/bloqueos_provider.dart';
import 'package:app_proyecto/providers/calendario_provider.dart';
import 'package:app_proyecto/providers/fichajes_provider.dart';
import 'package:app_proyecto/providers/solicitudes_provider.dart';
import 'package:app_proyecto/providers/tema_provider.dart';
import 'package:app_proyecto/screens/screens.dart';
import 'package:app_proyecto/screens/perfil/credenciales_screen.dart';
import 'package:app_proyecto/theme/app_tema.dart';
import 'package:app_proyecto/widgets/common/configuracion_servidor_dialog.dart';
import 'package:app_proyecto/widgets/widgets.dart';

class _Auth extends AuthProvider {
  _Auth(this.rol);
  final RolUsuario rol;

  @override
  Usuario get usuario => Usuario(
    username: 'docente_prueba',
    rol: rol,
    profesor: rol == RolUsuario.admin
        ? null
        : Profesor(
            id: 12,
            nombre: 'Profesor',
            apellidos: 'De Prueba',
            departamento: 'Departamento ficticio',
            especialidad: 'Prueba',
          ),
  );
}

class _Bloqueos extends BloqueosProvider {
  EstadoCarga estadoActual = EstadoCarga.vacio;
  bool recuperarAlCargar = false;
  int cargas = 0;
  List<BloqueoCalendario> datos = [];

  @override
  List<BloqueoCalendario> get bloqueos => datos;
  @override
  List<BloqueoCalendario> bloqueosDelDia(DateTime dia) => datos
      .where(
        (b) =>
            !DateUtils.dateOnly(dia).isBefore(b.fechaInicio) &&
            !DateUtils.dateOnly(dia).isAfter(b.fechaFin),
      )
      .toList();

  @override
  EstadoCarga get estado => estadoActual;
  @override
  String get mensajeError => 'No se han podido cargar los bloqueos.';
  @override
  Future<void> cargar() async {
    cargas++;
    if (recuperarAlCargar) estadoActual = EstadoCarga.vacio;
    notifyListeners();
  }
}

class _Solicitudes extends SolicitudesProvider {
  EstadoCarga estadoActual = EstadoCarga.vacio;
  bool recuperarAlCargar = false;
  int cargas = 0;

  @override
  EstadoCarga get estado => estadoActual;
  @override
  String get mensajeError => 'No se han podido cargar las solicitudes.';
  @override
  Future<void> cargar() async {
    cargas++;
    if (recuperarAlCargar) estadoActual = EstadoCarga.vacio;
    notifyListeners();
  }
}

class _Fichajes extends FichajesProvider {
  @override
  EstadoCarga get estado => EstadoCarga.ok;
  @override
  Future<void> cargar() async {}
}

class _Escenario {
  final bloqueos = _Bloqueos();
  final solicitudes = _Solicitudes();

  Future<void> abrir(
    WidgetTester tester,
    Widget pantalla,
    Size tamano, {
    RolUsuario rol = RolUsuario.profesor,
  }) async {
    tester.view.physicalSize = tamano;
    tester.view.devicePixelRatio = 1;
    tester.view.padding = const FakeViewPadding(top: 24, bottom: 16);
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);
    addTearDown(tester.view.resetPadding);
    addTearDown(tester.view.resetViewInsets);
    final auth = _Auth(rol);
    final fichajes = _Fichajes();
    final tema = TemaProvider();
    addTearDown(auth.dispose);
    addTearDown(fichajes.dispose);
    addTearDown(tema.dispose);
    addTearDown(bloqueos.dispose);
    addTearDown(solicitudes.dispose);
    await tester.pumpWidget(
      MultiProvider(
        providers: [
          ChangeNotifierProvider<AuthProvider>.value(value: auth),
          ChangeNotifierProvider<BloqueosProvider>.value(value: bloqueos),
          ChangeNotifierProvider<SolicitudesProvider>.value(value: solicitudes),
          ChangeNotifierProvider<FichajesProvider>.value(value: fichajes),
          ChangeNotifierProvider<TemaProvider>.value(value: tema),
        ],
        child: MaterialApp(
          theme: AppTema.claro,
          locale: const Locale('es'),
          supportedLocales: const [Locale('es')],
          localizationsDelegates: GlobalMaterialLocalizations.delegates,
          home: pantalla,
        ),
      ),
    );
    // El splash tiene un pulso continuo; no esperamos a que terminen todas sus animaciones.
    await tester.pump(const Duration(milliseconds: 1000));
    addTearDown(() => tester.pumpWidget(const SizedBox.shrink()));
  }
}

void main() {
  setUpAll(() => initializeDateFormatting('es'));
  setUp(() => SharedPreferences.setMockInitialValues({}));

  final pantallas = <String, Widget>{
    'Splash': const SplashScreen(duracion: Duration(days: 1)),
    'Login': const LoginScreen(),
    'Inicio': const MenuScreen(),
    'Calendario': const CalendarioScreen(),
    'Solicitudes': const SolicitudesScreen(),
    'Avisos': const AvisosScreen(),
    'Perfil': const PerfilScreen(),
    'Ajustes': const AjustesScreen(),
    'Credenciales': const CredencialesScreen(),
  };
  final tamanos = <String, Size>{
    'movil pequeno': const Size(320, 568),
    'tableta': const Size(1024, 1366),
    'horizontal': const Size(800, 400),
  };
  for (final pantalla in pantallas.entries) {
    for (final tamano in tamanos.entries) {
      testWidgets('${pantalla.key} sin desbordamientos en ${tamano.key}', (
        tester,
      ) async {
        await _Escenario().abrir(tester, pantalla.value, tamano.value);
        expect(tester.takeException(), isNull);
      });
    }
  }

  for (final tamano in tamanos.entries) {
    for (final pantalla in <String, Widget>{
      'Inicio': const MenuScreen(),
      'Perfil': const PerfilScreen(),
      'Calendario': const CalendarioScreen(),
    }.entries) {
      testWidgets('${pantalla.key} de ADMIN cabe en ${tamano.key}', (
        tester,
      ) async {
        await _Escenario().abrir(
          tester,
          pantalla.value,
          tamano.value,
          rol: RolUsuario.admin,
        );
        expect(tester.takeException(), isNull);
      });
    }
  }

  testWidgets('Calendario no muestra Dia libre mientras carga los bloqueos', (
    tester,
  ) async {
    final escenario = _Escenario();
    escenario.bloqueos.estadoActual = EstadoCarga.cargando;
    await escenario.abrir(
      tester,
      const CalendarioScreen(),
      const Size(600, 1000),
    );
    expect(find.text('Cargando calendario...'), findsOneWidget);
    expect(find.text('Día libre'), findsNothing);
    expect(
      tester
          .widget<IconButton>(
            find.byWidgetPredicate(
              (w) => w is IconButton && w.tooltip == 'Pedir día',
            ),
          )
          .onPressed,
      isNull,
    );
  });

  testWidgets('Calendario espera tambien las solicitudes del profesor', (
    tester,
  ) async {
    final escenario = _Escenario();
    escenario.solicitudes.estadoActual = EstadoCarga.cargando;
    await escenario.abrir(
      tester,
      const CalendarioScreen(),
      const Size(600, 1000),
    );
    expect(find.text('Cargando calendario...'), findsOneWidget);
    expect(find.text('Día libre'), findsNothing);
  });

  testWidgets(
    'Calendario muestra el error de bloqueos y permite reintentar ambas consultas',
    (tester) async {
      final escenario = _Escenario();
      escenario.bloqueos.estadoActual = EstadoCarga.error;
      await escenario.abrir(
        tester,
        const CalendarioScreen(),
        const Size(600, 1000),
      );
      expect(
        find.text('No se han podido cargar los bloqueos.'),
        findsOneWidget,
      );
      expect(find.text('Día libre'), findsNothing);
      escenario.bloqueos.recuperarAlCargar = true;
      escenario.solicitudes.recuperarAlCargar = true;
      await tester.tap(find.text('Reintentar'));
      await tester.pumpAndSettle();
      expect(find.text('Día libre'), findsOneWidget);
      expect(escenario.bloqueos.cargas, 2);
      expect(escenario.solicitudes.cargas, 2);
      expect(
        tester
            .widget<IconButton>(
              find.byWidgetPredicate(
                (w) => w is IconButton && w.tooltip == 'Pedir día',
              ),
            )
            .onPressed,
        isNotNull,
      );
    },
  );

  testWidgets(
    'Calendario muestra un error de solicitudes sin declarar el dia libre',
    (tester) async {
      final escenario = _Escenario();
      escenario.solicitudes.estadoActual = EstadoCarga.error;
      await escenario.abrir(
        tester,
        const CalendarioScreen(),
        const Size(600, 1000),
      );
      expect(
        find.text('No se han podido cargar las solicitudes.'),
        findsOneWidget,
      );
      expect(find.text('Día libre'), findsNothing);
    },
  );

  testWidgets(
    'Calendario de ADMIN ignora la carga de solicitudes que no necesita',
    (tester) async {
      final escenario = _Escenario();
      escenario.solicitudes.estadoActual = EstadoCarga.cargando;
      await escenario.abrir(
        tester,
        const CalendarioScreen(),
        const Size(600, 1000),
        rol: RolUsuario.admin,
      );
      expect(find.text('Día libre'), findsOneWidget);
      expect(find.text('Cargando calendario...'), findsNothing);
      expect(escenario.solicitudes.cargas, 0);
    },
  );

  testWidgets('Calendario muestra los datos recibidos y no el mensaje vacio', (
    tester,
  ) async {
    final escenario = _Escenario();
    final hoy = DateUtils.dateOnly(DateTime.now());
    escenario.bloqueos.estadoActual = EstadoCarga.ok;
    escenario.bloqueos.datos = [
      BloqueoCalendario(
        fechaInicio: hoy,
        fechaFin: hoy,
        tipo: 'Bloqueo ficticio',
      ),
    ];
    await escenario.abrir(
      tester,
      const CalendarioScreen(),
      const Size(600, 1000),
    );
    expect(find.text('Bloqueo ficticio'), findsOneWidget);
    expect(find.text('Día libre'), findsNothing);
  });

  testWidgets('Calendario conserva el gesto de plegado en vertical', (
    tester,
  ) async {
    await _Escenario().abrir(
      tester,
      const CalendarioScreen(),
      const Size(600, 1000),
    );
    final calendario = tester
        .element(find.byType(CalendarioCabecera))
        .read<CalendarioProvider>();
    expect(calendario.plegado, isFalse);
    await tester.fling(
      find.byType(CalendarioPanel),
      const Offset(0, -120),
      800,
    );
    await tester.pumpAndSettle();
    expect(calendario.plegado, isTrue);
    await tester.tap(find.byType(CalendarioBotonPlegar));
    await tester.pumpAndSettle();
    expect(calendario.plegado, isFalse);
  });

  testWidgets(
    'En horizontal se pueden desplazar y alcanzar las ultimas filas del mes',
    (tester) async {
      await _Escenario().abrir(
        tester,
        const CalendarioScreen(),
        const Size(800, 400),
      );
      final calendario = tester
          .element(find.byType(CalendarioCabecera))
          .read<CalendarioProvider>();
      calendario.seleccionarDia(DateTime(2026, 11, 2));
      await tester.pumpAndSettle();
      await tester.timedDragFrom(
        const Offset(400, 180),
        const Offset(0, -180),
        const Duration(seconds: 2),
      );
      await tester.pumpAndSettle();
      expect(calendario.plegado, isFalse);
      expect(find.text('30').hitTestable(), findsOneWidget);
    },
  );

  testWidgets(
    'Login permite alcanzar Entrar con teclado abierto en movil pequeno',
    (tester) async {
      await _Escenario().abrir(
        tester,
        const LoginScreen(),
        const Size(320, 568),
      );
      await tester.showKeyboard(find.widgetWithText(TextField, 'Contraseña'));
      tester.view.viewInsets = const FakeViewPadding(bottom: 240);
      await tester.pump(const Duration(milliseconds: 300));
      await tester.ensureVisible(find.text('ENTRAR'));
      await tester.pump();
      expect(
        tester.getBottomRight(find.text('ENTRAR')).dy,
        lessThanOrEqualTo(328),
      );
      expect(tester.takeException(), isNull);
    },
  );

  for (final tamano in <Size>[const Size(320, 568), const Size(800, 400)]) {
    testWidgets('El formulario de solicitud y su selector caben en $tamano', (
      tester,
    ) async {
      await _Escenario().abrir(tester, const CalendarioScreen(), tamano);
      await tester.tap(find.byTooltip('Pedir día'));
      await tester.pumpAndSettle();
      expect(find.byType(PedirDiaSheet), findsOneWidget);
      expect(find.text('Enviar solicitud').hitTestable(), findsOneWidget);
      expect(tester.takeException(), isNull);
      await tester.tap(find.text('Elegir fecha'));
      await tester.pumpAndSettle();
      expect(find.byType(DatePickerDialog), findsOneWidget);
      expect(tester.takeException(), isNull);
    });
  }

  testWidgets('Credenciales permite alcanzar Guardar con teclado abierto', (
    tester,
  ) async {
    await _Escenario().abrir(
      tester,
      const CredencialesScreen(),
      const Size(320, 568),
    );
    await tester.showKeyboard(
      find.widgetWithText(TextFormField, 'Contraseña actual'),
    );
    tester.view.viewInsets = const FakeViewPadding(bottom: 240);
    await tester.pump(const Duration(milliseconds: 300));
    await tester.scrollUntilVisible(
      find.text('Guardar y volver al inicio de sesión'),
      120,
      scrollable: find.byType(Scrollable).first,
    );
    await tester.pump();
    expect(
      tester
          .getBottomRight(find.text('Guardar y volver al inicio de sesión'))
          .dy,
      lessThanOrEqualTo(328),
    );
    expect(tester.takeException(), isNull);
  });

  testWidgets(
    'El dialogo del servidor permite editar con teclado en movil pequeno',
    (tester) async {
      await _Escenario().abrir(
        tester,
        const LoginScreen(),
        const Size(320, 568),
      );
      mostrarConfiguracionServidor(tester.element(find.byType(LoginScreen)));
      await tester.pumpAndSettle();
      await tester.showKeyboard(find.byType(TextFormField));
      tester.view.viewInsets = const FakeViewPadding(bottom: 240);
      await tester.pumpAndSettle();
      expect(tester.takeException(), isNull);
    },
  );
}
