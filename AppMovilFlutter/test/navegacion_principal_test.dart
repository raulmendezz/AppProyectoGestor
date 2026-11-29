import 'package:flutter/material.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:intl/date_symbol_data_local.dart';
import 'package:intl/intl.dart';
import 'package:provider/provider.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:app_proyecto/config/api_config.dart';
import 'package:app_proyecto/models/models.dart';
import 'package:app_proyecto/providers/auth_provider.dart';
import 'package:app_proyecto/providers/fichajes_provider.dart';
import 'package:app_proyecto/providers/bloqueos_provider.dart';
import 'package:app_proyecto/providers/calendario_provider.dart';
import 'package:app_proyecto/providers/solicitudes_provider.dart';
import 'package:app_proyecto/providers/tema_provider.dart';
import 'package:app_proyecto/screens/screens.dart';
import 'package:app_proyecto/theme/app_tema.dart';
import 'package:app_proyecto/services/auth_service.dart';
import 'package:app_proyecto/widgets/widgets.dart';

final _profesor = Profesor(
  id: 1,
  nombre: 'Ana',
  apellidos: 'García',
  departamento: 'Informática',
  especialidad: 'Sistemas',
);

class _Auth extends AuthProvider {
  _Auth(RolUsuario rol)
    : _usuario = Usuario(username: 'ana', rol: rol, profesor: _profesor);

  Usuario? _usuario;

  @override
  Usuario? get usuario => _usuario;

  @override
  void cerrarSesion() {
    _usuario = null;
    super.cerrarSesion();
  }
}

class _Bloqueos extends BloqueosProvider {
  int cargas = 0;
  bool falla = false;
  List<BloqueoCalendario> datos = [];

  @override
  List<BloqueoCalendario> get bloqueos => datos;

  @override
  List<BloqueoCalendario> bloqueosDelDia(DateTime dia) {
    final fecha = DateUtils.dateOnly(dia);
    return datos
        .where(
          (b) => !fecha.isBefore(b.fechaInicio) && !fecha.isAfter(b.fechaFin),
        )
        .toList();
  }

  @override
  EstadoCarga get estado => falla ? EstadoCarga.error : EstadoCarga.ok;

  @override
  String get mensajeError => 'No se puede conectar con el servidor.';

  @override
  Future<void> cargar() async {
    cargas++;
    notifyListeners();
  }
}

class _Fichajes extends FichajesProvider {
  @override
  EstadoCarga get estado => EstadoCarga.ok;

  @override
  Future<void> cargar() async {}
}

class _Solicitudes extends SolicitudesProvider {
  int cargas = 0;
  int limpiezas = 0;
  DateTime? fechaEnviada;
  List<SolicitudAsuntoPropio>? siguientes;
  List<SolicitudAsuntoPropio> datos = [];

  @override
  List<SolicitudAsuntoPropio> get solicitudes => datos;

  @override
  EstadoCarga get estado => datos.isEmpty ? EstadoCarga.vacio : EstadoCarga.ok;

  @override
  Future<void> cargar() async {
    cargas++;
    if (siguientes != null) {
      datos = siguientes!;
      siguientes = null;
    }
    notifyListeners();
  }

  @override
  Future<String?> crear(
    DateTime fecha,
    TipoLectivo tipoLectivo,
    Profesor profesor,
  ) async {
    fechaEnviada = fecha;
    datos.add(
      SolicitudAsuntoPropio(
        fecha: fecha,
        estado: EstadoSolicitud.pendiente,
        tipoLectivo: tipoLectivo,
        profesor: profesor,
      ),
    );
    notifyListeners();
    return null;
  }

  @override
  void limpiar() {
    limpiezas++;
    datos.clear();
    super.limpiar();
  }
}

class _Rutas extends NavigatorObserver {
  final rutas = <Route<dynamic>>[];

  @override
  void didPush(Route<dynamic> route, Route<dynamic>? previousRoute) {
    rutas.add(route);
  }

  @override
  void didPop(Route<dynamic> route, Route<dynamic>? previousRoute) {
    rutas.remove(route);
  }
}

class _Escenario {
  final bloqueos = _Bloqueos();
  final solicitudes = _Solicitudes();
  final rutas = _Rutas();
  final navigator = GlobalKey<NavigatorState>();
  late _Auth auth;
  final tema = TemaProvider();
  final fichajes = _Fichajes();

  Future<void> iniciar(
    WidgetTester tester, {
    RolUsuario rol = RolUsuario.profesor,
    Widget home = const MenuScreen(),
  }) async {
    // La fuente de pruebas tiene glifos más anchos que Roboto.
    tester.view.physicalSize = const Size(600, 1000);
    tester.view.devicePixelRatio = 1;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);
    addTearDown(bloqueos.dispose);
    addTearDown(solicitudes.dispose);
    addTearDown(tema.dispose);
    addTearDown(fichajes.dispose);
    auth = _Auth(rol);
    addTearDown(auth.dispose);

    await tester.pumpWidget(
      MultiProvider(
        providers: [
          ChangeNotifierProvider<AuthProvider>.value(value: auth),
          ChangeNotifierProvider<FichajesProvider>.value(value: fichajes),
          ChangeNotifierProvider<TemaProvider>.value(value: tema),
          ChangeNotifierProvider<BloqueosProvider>.value(value: bloqueos),
          ChangeNotifierProvider<SolicitudesProvider>.value(value: solicitudes),
        ],
        child: Consumer<TemaProvider>(
          builder: (_, tema, _) => MaterialApp(
            theme: AppTema.claro,
            darkTheme: AppTema.oscuro,
            themeMode: tema.modo,
            navigatorKey: navigator,
            navigatorObservers: [rutas],
            localizationsDelegates: GlobalMaterialLocalizations.delegates,
            supportedLocales: const [Locale('es')],
            locale: const Locale('es'),
            home: home,
          ),
        ),
      ),
    );
    await tester.pumpAndSettle();
    addTearDown(() => tester.pumpWidget(const SizedBox.shrink()));
  }
}

Future<void> _pulsar(WidgetTester tester, IconData icono) async {
  await tester.tap(
    find.descendant(
      of: find.byType(BottomNavigationBar),
      matching: find.byIcon(icono),
    ),
  );
  await tester.pumpAndSettle();
  expect(tester.takeException(), isNull);
}

void main() {
  setUpAll(() => initializeDateFormatting('es'));
  setUp(() {
    SharedPreferences.setMockInitialValues({});
    final urlAnterior = ApiConfig.urlBase;
    final tokenAnterior = AuthService.token;
    ApiConfig.urlBase = 'http://servidor-pruebas:8080';
    addTearDown(() {
      ApiConfig.urlBase = urlAnterior;
      AuthService.token = tokenAnterior;
    });
  });

  testWidgets('los cinco destinos funcionan sin acumular rutas', (
    tester,
  ) async {
    final escenario = _Escenario();
    await escenario.iniciar(tester);

    final destinos = [
      (Icons.calendar_today, CalendarioScreen, 1),
      (Icons.description_outlined, SolicitudesScreen, 2),
      (Icons.notifications_none, AvisosScreen, 3),
      (Icons.badge_outlined, PerfilScreen, 4),
      (Icons.calendar_today, CalendarioScreen, 1),
    ];
    for (final (icono, pantalla, indice) in destinos) {
      await _pulsar(tester, icono);
      expect(find.byType(pantalla), findsOneWidget);
      expect(
        tester
            .widget<BottomNavigationBar>(find.byType(BottomNavigationBar))
            .currentIndex,
        indice,
      );
      expect(escenario.rutas.rutas.length, 2);
      // Pulsar de nuevo la sección actual conserva la pantalla y sus datos.
      final cargas = escenario.bloqueos.cargas;
      await _pulsar(tester, icono);
      expect(escenario.rutas.rutas.length, 2);
      expect(escenario.bloqueos.cargas, cargas);
    }

    escenario.navigator.currentState!.pop();
    await tester.pumpAndSettle();
    expect(find.byType(MenuScreen), findsOneWidget);
    expect(escenario.rutas.rutas.length, 1);

    await _pulsar(tester, Icons.badge_outlined);
    await _pulsar(tester, Icons.home_outlined);
    expect(find.byType(MenuScreen), findsOneWidget);
    expect(escenario.rutas.rutas.length, 1);
  });

  testWidgets('el administrador navega sin acceder a permisos ni solicitudes', (
    tester,
  ) async {
    final escenario = _Escenario();
    await escenario.iniciar(tester, rol: RolUsuario.admin);
    final barra = tester.widget<BottomNavigationBar>(
      find.byType(BottomNavigationBar),
    );
    expect(barra.items.map((item) => item.label), [
      'Inicio',
      'Calendario',
      'Avisos',
      'Perfil',
    ]);

    await _pulsar(tester, Icons.calendar_today);
    await _pulsar(tester, Icons.notifications_none);
    expect(find.byType(AvisosScreen), findsOneWidget);
    expect(find.text('Solicitudes resueltas'), findsNothing);
    await _pulsar(tester, Icons.badge_outlined);
    expect(
      tester
          .widget<BottomNavigationBar>(find.byType(BottomNavigationBar))
          .currentIndex,
      3,
    );
    expect(escenario.solicitudes.cargas, 0);
  });

  testWidgets(
    'Avisos muestra resoluciones y bloqueos vigentes, y permite actualizar',
    (tester) async {
      final escenario = _Escenario();
      final hoy = DateUtils.dateOnly(DateTime.now());
      escenario.solicitudes.datos = [
        for (final estado in EstadoSolicitud.values)
          SolicitudAsuntoPropio(
            fecha: hoy,
            estado: estado,
            tipoLectivo: TipoLectivo.lectivo,
            profesor: _profesor,
          ),
      ];
      escenario.bloqueos.datos = [
        BloqueoCalendario(fechaInicio: hoy, fechaFin: hoy, tipo: 'ACTUAL'),
        BloqueoCalendario(
          fechaInicio: hoy.add(const Duration(days: 7)),
          fechaFin: hoy.add(const Duration(days: 8)),
          tipo: 'PRÓXIMO',
        ),
        BloqueoCalendario(
          fechaInicio: hoy.subtract(const Duration(days: 3)),
          fechaFin: hoy.subtract(const Duration(days: 1)),
          tipo: 'PASADO',
        ),
      ];
      await escenario.iniciar(tester);
      // La tarjeta de Inicio comparte el mismo destino que la barra.
      await tester.tap(find.text('Avisos').first);
      await tester.pumpAndSettle();
      expect(find.byType(AvisosScreen), findsOneWidget);
      expect(find.byType(SolicitudCard), findsNWidgets(2));
      expect(find.text('Pendiente'), findsNothing);
      expect(find.text('Aprobada'), findsOneWidget);
      expect(find.text('Rechazada'), findsOneWidget);
      expect(find.text('ACTUAL'), findsOneWidget);
      expect(find.text('PRÓXIMO'), findsOneWidget);
      expect(find.text('PASADO'), findsNothing);

      await tester.tap(find.byTooltip('Actualizar avisos'));
      await tester.pumpAndSettle();
      expect(escenario.bloqueos.cargas, 2);
      expect(escenario.solicitudes.cargas, 2);
      expect(tester.takeException(), isNull);
    },
  );

  testWidgets(
    'Avisos muestra errores, permite reintentar y explica las listas vacías',
    (tester) async {
      final escenario = _Escenario();
      escenario.bloqueos.falla = true;
      await escenario.iniciar(tester);
      await _pulsar(tester, Icons.notifications_none);
      expect(
        find.text('No se puede conectar con el servidor.'),
        findsOneWidget,
      );
      expect(find.text('No tienes solicitudes resueltas.'), findsOneWidget);

      escenario.bloqueos.falla = false;
      await tester.tap(find.text('Reintentar'));
      await tester.pumpAndSettle();
      expect(find.text('No se puede conectar con el servidor.'), findsNothing);
      expect(
        find.text('No hay bloqueos del calendario previstos.'),
        findsOneWidget,
      );
      expect(escenario.bloqueos.cargas, 2);
      expect(tester.takeException(), isNull);
    },
  );
  testWidgets('la búsqueda del calendario cambia la fecha seleccionada', (
    tester,
  ) async {
    final escenario = _Escenario();
    await escenario.iniciar(tester);
    await _pulsar(tester, Icons.calendar_today);
    final calendario = tester
        .element(find.byType(CalendarioCabecera))
        .read<CalendarioProvider>();
    final objetivo = DateTime(DateTime.now().year + 1, 2, 12);
    await tester.tap(find.byTooltip('Buscar fecha'));
    await tester.pumpAndSettle();
    expect(find.byType(DatePickerDialog), findsOneWidget);
    await tester.tap(find.byIcon(Icons.edit_outlined));
    await tester.pumpAndSettle();
    await tester.enterText(
      find.byType(TextFormField),
      DateFormat.yMd('es').format(objetivo),
    );
    final aceptar = MaterialLocalizations.of(
      tester.element(find.byType(DatePickerDialog)),
    ).okButtonLabel;
    await tester.tap(find.text(aceptar));
    await tester.pumpAndSettle();
    expect(calendario.diaSeleccionado, objetivo);
    expect(calendario.mesVisible, DateTime(objetivo.year, objetivo.month));
    expect(tester.takeException(), isNull);
  });

  testWidgets(
    'el botón del calendario pide el día seleccionado y muestra la confirmación',
    (tester) async {
      final escenario = _Escenario();
      await escenario.iniciar(tester);
      await _pulsar(tester, Icons.calendar_today);
      final calendario = tester
          .element(find.byType(CalendarioCabecera))
          .read<CalendarioProvider>();
      var fecha = DateUtils.dateOnly(DateTime.now())
          .add(const Duration(days: 14));
      while (fecha.weekday > DateTime.friday) {
        fecha = fecha.add(const Duration(days: 1));
      }
      calendario.seleccionarDia(fecha);
      await tester.pumpAndSettle();
      await tester.tap(find.byTooltip('Pedir día'));
      await tester.pumpAndSettle();
      expect(find.byType(PedirDiaSheet), findsOneWidget);
      await tester.tap(find.text('Enviar solicitud'));
      await tester.pumpAndSettle();
      expect(escenario.solicitudes.fechaEnviada, fecha);
      expect(find.byType(PedirDiaSheet), findsNothing);
      expect(
        find.text('Solicitud enviada. Queda pendiente de aprobar.'),
        findsOneWidget,
      );
      expect(tester.takeException(), isNull);
    },
  );

  testWidgets(
    'un día bloqueado no queda preseleccionado y los errores impiden abrir solicitudes',
    (tester) async {
      final escenario = _Escenario();
      var fecha = DateUtils.dateOnly(DateTime.now())
          .add(const Duration(days: 14));
      while (fecha.weekday > DateTime.friday) {
        fecha = fecha.add(const Duration(days: 1));
      }
      escenario.bloqueos.datos = [
        BloqueoCalendario(
          fechaInicio: fecha,
          fechaFin: fecha,
          tipo: 'VACACIONES',
        ),
      ];
      await escenario.iniciar(tester);
      await _pulsar(tester, Icons.calendar_today);
      tester
          .element(find.byType(CalendarioCabecera))
          .read<CalendarioProvider>()
          .seleccionarDia(fecha);
      await tester.pumpAndSettle();
      await tester.tap(find.byTooltip('Pedir día'));
      await tester.pumpAndSettle();
      expect(find.text('Elegir fecha'), findsOneWidget);
      expect(
        tester
            .widget<ElevatedButton>(
              find.widgetWithText(ElevatedButton, 'Enviar solicitud'),
            )
            .onPressed,
        isNull,
      );
      escenario.navigator.currentState!.pop();
      await tester.pumpAndSettle();
      escenario.bloqueos.falla = true;
      await escenario.bloqueos.cargar();
      await tester.pumpAndSettle();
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
      expect(escenario.solicitudes.fechaEnviada, isNull);
      expect(tester.takeException(), isNull);
    },
  );

  testWidgets(
    'el calendario del administrador permite buscar pero no pedir días',
    (tester) async {
      final escenario = _Escenario();
      await escenario.iniciar(tester, rol: RolUsuario.admin);
      await _pulsar(tester, Icons.calendar_today);
      expect(find.byTooltip('Buscar fecha'), findsOneWidget);
      expect(find.byTooltip('Pedir día'), findsNothing);
      expect(escenario.solicitudes.cargas, 0);
    },
  );

  testWidgets(
    'Ajustes cambia el tema y cancelar o guardar la misma URL conserva la sesión',
    (tester) async {
      final escenario = _Escenario();
      await escenario.iniciar(tester);
      await tester.ensureVisible(find.text('Ajustes'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Ajustes'));
      await tester.pumpAndSettle();
      expect(find.byType(AjustesScreen), findsOneWidget);
      await tester.tap(find.byType(SwitchListTile));
      await tester.pumpAndSettle();
      expect(escenario.tema.esOscuro, isTrue);
      expect(
        Theme.of(tester.element(find.byType(AjustesScreen))).brightness,
        Brightness.dark,
      );
      await tester.tap(find.text('Servidor'));
      await tester.pumpAndSettle();
      await tester.enterText(
        find.byType(TextFormField),
        'http://otro-servidor:8080',
      );
      await tester.tap(find.text('Cancelar'));
      await tester.pumpAndSettle();
      expect(ApiConfig.urlBase, 'http://servidor-pruebas:8080');
      expect(escenario.auth.usuario, isNotNull);
      await tester.tap(find.text('Servidor'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Guardar y cerrar sesión'));
      await tester.pumpAndSettle();
      expect(find.byType(AjustesScreen), findsOneWidget);
      expect(escenario.auth.usuario, isNotNull);
      expect(escenario.solicitudes.limpiezas, 0);
      expect(tester.takeException(), isNull);
    },
  );

  testWidgets('cambiar el servidor guarda la URL y cierra la sesión anterior', (
    tester,
  ) async {
    final escenario = _Escenario();
    await escenario.iniciar(tester);
    AuthService.token = 'token-del-servidor-anterior';
    await tester.ensureVisible(find.text('Ajustes'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Ajustes'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Servidor'));
    await tester.pumpAndSettle();
    await tester.enterText(
      find.byType(TextFormField),
      '  http://nuevo-servidor:8080/  ',
    );
    await tester.tap(find.text('Guardar y cerrar sesión'));
    await tester.pumpAndSettle();
    expect(ApiConfig.urlBase, 'http://nuevo-servidor:8080');
    expect(
      (await SharedPreferences.getInstance()).getString('server_url'),
      ApiConfig.urlBase,
    );
    expect(AuthService.token, isNull);
    expect(escenario.auth.usuario, isNull);
    expect(escenario.solicitudes.limpiezas, 1);
    expect(find.byType(LoginScreen), findsOneWidget);
    expect(escenario.navigator.currentState!.canPop(), isFalse);
    expect(tester.takeException(), isNull);
  });

  testWidgets(
    'el login valida la URL y permite mostrar la contraseña sin perder el texto',
    (tester) async {
      final escenario = _Escenario();
      await escenario.iniciar(tester, home: const LoginScreen());
      final password = find.widgetWithText(TextField, 'Contraseña');
      await tester.enterText(password, 'clave-de-prueba');
      expect(tester.widget<TextField>(password).obscureText, isTrue);
      await tester.tap(find.byTooltip('Mostrar contraseña'));
      await tester.pumpAndSettle();
      expect(tester.widget<TextField>(password).obscureText, isFalse);
      expect(
        tester.widget<TextField>(password).controller!.text,
        'clave-de-prueba',
      );
      await tester.tap(find.byTooltip('Ocultar contraseña'));
      await tester.pumpAndSettle();
      expect(tester.widget<TextField>(password).obscureText, isTrue);
      await tester.tap(find.byTooltip('Configurar servidor'));
      await tester.pumpAndSettle();
      await tester.enterText(find.byType(TextFormField), 'esto no es una URL');
      await tester.tap(find.text('Guardar'));
      await tester.pumpAndSettle();
      expect(
        find.text('Usa una URL como http://192.168.1.10:8080'),
        findsOneWidget,
      );
      expect(ApiConfig.urlBase, 'http://servidor-pruebas:8080');
      await tester.enterText(
        find.byType(TextFormField),
        'http://servidor-login:8080/',
      );
      await tester.tap(find.text('Guardar'));
      await tester.pumpAndSettle();
      expect(ApiConfig.urlBase, 'http://servidor-login:8080');
      expect(find.byType(AlertDialog), findsNothing);
      expect(tester.takeException(), isNull);
    },
  );

  testWidgets(
    'deslizar una lista vacía actualiza y muestra las solicitudes recibidas',
    (tester) async {
      final escenario = _Escenario();
      await escenario.iniciar(tester);
      await _pulsar(tester, Icons.description_outlined);
      expect(
        find.textContaining('Aún no has pedido ningún día.'),
        findsOneWidget,
      );
      escenario.solicitudes.siguientes = [
        SolicitudAsuntoPropio(
          fecha: DateUtils.dateOnly(DateTime.now()),
          estado: EstadoSolicitud.aprobada,
          tipoLectivo: TipoLectivo.lectivo,
          profesor: _profesor,
        ),
      ];
      await tester.drag(find.byType(CustomScrollView), const Offset(0, 350));
      await tester.pumpAndSettle();
      expect(escenario.solicitudes.cargas, 2);
      expect(escenario.bloqueos.cargas, 2);
      expect(find.byType(SolicitudCard), findsOneWidget);
      expect(find.text('Aprobada'), findsOneWidget);
      expect(tester.takeException(), isNull);
    },
  );

  testWidgets(
    'cerrar sesión requiere confirmar y limpia los datos al aceptar',
    (tester) async {
      final escenario = _Escenario();
      await escenario.iniciar(tester);
      AuthService.token = 'token-de-prueba';
      await tester.scrollUntilVisible(
        find.text('Cerrar sesión'),
        200,
        scrollable: find.byType(Scrollable).first,
      );
      await tester.pumpAndSettle();
      await tester.tap(find.text('Cerrar sesión'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Cancelar'));
      await tester.pumpAndSettle();
      expect(AuthService.token, 'token-de-prueba');
      expect(escenario.auth.usuario, isNotNull);
      expect(escenario.solicitudes.limpiezas, 0);
      await tester.tap(find.text('Cerrar sesión'));
      await tester.pumpAndSettle();
      await tester.tap(find.widgetWithText(TextButton, 'Cerrar sesión'));
      await tester.pumpAndSettle();
      expect(AuthService.token, isNull);
      expect(escenario.auth.usuario, isNull);
      expect(escenario.solicitudes.limpiezas, 1);
      expect(find.byType(LoginScreen), findsOneWidget);
      expect(escenario.navigator.currentState!.canPop(), isFalse);
      expect(tester.takeException(), isNull);
    },
  );
}
