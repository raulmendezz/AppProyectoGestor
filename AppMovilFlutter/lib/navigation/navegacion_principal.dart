import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:app_proyecto/models/models.dart';
import 'package:app_proyecto/providers/auth_provider.dart';
import 'package:app_proyecto/screens/screens.dart';

// Inicio permanece como raíz: cambiar de sección no acumula pantallas.
void abrirSeccion(BuildContext context, int indice) {
  if (indice == 2 &&
      context.read<AuthProvider>().usuario?.rol == RolUsuario.admin) {
    return;
  }

  final Widget? destino = switch (indice) {
    0 => null,
    1 => const CalendarioScreen(),
    2 => const SolicitudesScreen(),
    3 => const AvisosScreen(),
    4 => const PerfilScreen(),
    5 => const AjustesScreen(),
    _ => null,
  };
  if (indice != 0 && destino == null) return;

  final navigator = Navigator.of(context);
  navigator.popUntil((route) => route.isFirst);
  if (destino != null) {
    navigator.push(MaterialPageRoute(builder: (_) => destino));
  }
}
