import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:app_proyecto/models/models.dart';
import 'package:app_proyecto/providers/auth_provider.dart';
import 'package:app_proyecto/providers/bloqueos_provider.dart';
import 'package:app_proyecto/providers/solicitudes_provider.dart';
import 'package:app_proyecto/utils/utils.dart';
import 'package:app_proyecto/widgets/widgets.dart';

class AvisosScreen extends StatefulWidget {
  const AvisosScreen({super.key});

  @override
  State<AvisosScreen> createState() => _AvisosScreenState();
}

class _AvisosScreenState extends State<AvisosScreen> {
  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (mounted) _cargar();
    });
  }

  Future<void> _cargar() async {
    final esAdmin =
        context.read<AuthProvider>().usuario?.rol == RolUsuario.admin;
    await Future.wait([
      context.read<BloqueosProvider>().cargar(),
      if (!esAdmin) context.read<SolicitudesProvider>().cargar(),
    ]);
  }

  @override
  Widget build(BuildContext context) {
    final esAdmin =
        context.watch<AuthProvider>().usuario?.rol == RolUsuario.admin;
    final bloqueos = context.watch<BloqueosProvider>();
    final solicitudes = context.watch<SolicitudesProvider>();
    final hoy = soloFecha(DateTime.now());
    final vigentes =
        bloqueos.bloqueos
            .where((bloqueo) => !bloqueo.fechaFin.isBefore(hoy))
            .toList()
          ..sort((a, b) => a.fechaInicio.compareTo(b.fechaInicio));
    final resueltas = solicitudes.solicitudes
        .where((solicitud) => solicitud.estado != EstadoSolicitud.pendiente)
        .toList();

    return Scaffold(
      bottomNavigationBar: const CustomBottomNavBar(currentIndex: 3),
      body: Column(
        children: [
          CurvedHeader(
            height: 120,
            child: SafeArea(
              child: Row(
                children: [
                  IconButton(
                    icon: const Icon(Icons.arrow_back, color: Colors.white),
                    onPressed: () => Navigator.pop(context),
                  ),
                  const Expanded(
                    child: Center(
                      child: Text(
                        'Avisos',
                        style: TextStyle(
                          color: Colors.white,
                          fontSize: 18,
                          fontWeight: FontWeight.bold,
                        ),
                      ),
                    ),
                  ),
                  IconButton(
                    tooltip: 'Actualizar avisos',
                    icon: const Icon(Icons.refresh, color: Colors.white),
                    onPressed:
                        bloqueos.estado == EstadoCarga.cargando ||
                            (!esAdmin &&
                                solicitudes.estado == EstadoCarga.cargando)
                        ? null
                        : _cargar,
                  ),
                ],
              ),
            ),
          ),
          Expanded(
            child: RefreshIndicator(
              onRefresh: _cargar,
              child: ListView(
                physics: const AlwaysScrollableScrollPhysics(),
                padding: const EdgeInsets.all(24),
                children: [
                  if (!esAdmin) ...[
                    _seccion(
                      titulo: 'Solicitudes resueltas',
                      estado: solicitudes.estado,
                      error: solicitudes.mensajeError,
                      vacio: 'No tienes solicitudes resueltas.',
                      tarjetas: resueltas
                          .map((s) => SolicitudCard(solicitud: s))
                          .toList(),
                    ),
                    const SizedBox(height: 24),
                  ],
                  _seccion(
                    titulo: 'Bloqueos actuales y próximos',
                    estado: bloqueos.estado,
                    error: bloqueos.mensajeError,
                    vacio: 'No hay bloqueos del calendario previstos.',
                    tarjetas: vigentes
                        .map((b) => BloqueoCard(bloqueo: b))
                        .toList(),
                  ),
                ],
              ),
            ),
          ),
        ],
      ),
    );
  }

  Widget _seccion({
    required String titulo,
    required EstadoCarga estado,
    required String error,
    required String vacio,
    required List<Widget> tarjetas,
  }) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(titulo, style: Theme.of(context).textTheme.titleMedium),
        const SizedBox(height: 12),
        if (estado == EstadoCarga.cargando)
          const Center(child: CircularProgressIndicator())
        else if (estado == EstadoCarga.error) ...[
          Text(
            error,
            style: TextStyle(color: Theme.of(context).colorScheme.error),
          ),
          TextButton(onPressed: _cargar, child: const Text('Reintentar')),
        ] else if (tarjetas.isEmpty)
          Text(vacio)
        else
          ...tarjetas,
      ],
    );
  }
}
