import 'dart:async';

import 'package:flutter/material.dart';
import 'package:intl/intl.dart';
import 'package:provider/provider.dart';
import 'package:app_proyecto/models/estado_carga.dart';
import 'package:app_proyecto/models/usuario.dart';
import 'package:app_proyecto/providers/auth_provider.dart';
import 'package:app_proyecto/providers/fichajes_provider.dart';

class PanelInicio extends StatefulWidget {
  const PanelInicio({super.key});

  @override
  State<PanelInicio> createState() => _PanelInicioState();
}

class _PanelInicioState extends State<PanelInicio> with WidgetsBindingObserver {
  Timer? _temporizador;
  DateTime _ahora = DateTime.now();

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _iniciarReloj();
    WidgetsBinding.instance.addPostFrameCallback((_) => _cargarFichaje());
  }

  void _iniciarReloj() {
    _temporizador?.cancel();
    _temporizador = Timer.periodic(const Duration(seconds: 1), (_) {
      if (mounted) setState(() => _ahora = DateTime.now());
    });
  }

  void _cargarFichaje() {
    if (mounted &&
        context.read<AuthProvider>().usuario?.rol == RolUsuario.profesor) {
      context.read<FichajesProvider>().cargar();
    }
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) {
      setState(() => _ahora = DateTime.now());
      _iniciarReloj();
      _cargarFichaje();
    } else {
      _temporizador?.cancel();
    }
  }

  @override
  void dispose() {
    _temporizador?.cancel();
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  Future<void> _fichar() async {
    final fichajes = context.read<FichajesProvider>();
    final entrada = !fichajes.fichado;
    final error = await fichajes.cambiar();
    if (!mounted || error != null) return;
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(entrada ? 'Entrada registrada.' : 'Salida registrada.'),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final esProfesor =
        context.watch<AuthProvider>().usuario?.rol == RolUsuario.profesor;
    final fichajes = context.watch<FichajesProvider>();
    final ocupado =
        fichajes.guardando || fichajes.estado == EstadoCarga.cargando;
    return Padding(
      padding: const EdgeInsets.fromLTRB(24, 16, 24, 0),
      child: Card(
        child: Padding(
          padding: const EdgeInsets.all(20),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                children: [
                  Icon(
                    Icons.access_time,
                    color: Theme.of(context).colorScheme.primary,
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          DateFormat('HH:mm:ss').format(_ahora),
                          style: Theme.of(context).textTheme.headlineMedium,
                        ),
                        Text(DateFormat('EEEE, d MMMM', 'es').format(_ahora)),
                      ],
                    ),
                  ),
                  if (esProfesor)
                    IconButton(
                      tooltip: 'Actualizar fichaje',
                      onPressed: ocupado ? null : _cargarFichaje,
                      icon: const Icon(Icons.refresh),
                    ),
                ],
              ),
              if (esProfesor) ...[
                const Divider(height: 28),
                if (fichajes.estado == EstadoCarga.error)
                  Text(
                    fichajes.mensajeError,
                    style: TextStyle(
                      color: Theme.of(context).colorScheme.error,
                    ),
                  )
                else
                  Text(
                    fichajes.fichado
                        ? 'Entrada: ${DateFormat('dd/MM HH:mm').format(fichajes.actual!.entrada.toLocal())}'
                        : 'Sin fichaje abierto.',
                  ),
                const SizedBox(height: 12),
                SizedBox(
                  width: double.infinity,
                  child: FilledButton.icon(
                    onPressed: ocupado || fichajes.estado != EstadoCarga.ok
                        ? null
                        : _fichar,
                    icon: ocupado
                        ? const SizedBox(
                            width: 18,
                            height: 18,
                            child: CircularProgressIndicator(strokeWidth: 2),
                          )
                        : Icon(fichajes.fichado ? Icons.logout : Icons.login),
                    label: Text(
                      fichajes.guardando
                          ? 'Guardando…'
                          : fichajes.estado == EstadoCarga.cargando
                          ? 'Consultando…'
                          : fichajes.fichado
                          ? 'Desfichar'
                          : 'Fichar',
                    ),
                  ),
                ),
              ],
            ],
          ),
        ),
      ),
    );
  }
}
