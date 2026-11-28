import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:app_proyecto/models/models.dart';
import 'package:app_proyecto/navigation/navegacion_principal.dart';
import 'package:app_proyecto/providers/auth_provider.dart';

class CustomBottomNavBar extends StatelessWidget {
  final int currentIndex;

  const CustomBottomNavBar({super.key, required this.currentIndex});

  @override
  Widget build(BuildContext context) {
    final esAdmin =
        context.watch<AuthProvider>().usuario?.rol == RolUsuario.admin;
    // Los índices de las secciones se mantienen aunque Permisos se oculte.
    final secciones = [0, 1, if (!esAdmin) 2, 3, 4];
    return BottomNavigationBar(
      type: BottomNavigationBarType.fixed,
      backgroundColor: const Color(0xFF1C3A70),
      selectedItemColor: Colors.amber,
      unselectedItemColor: Colors.white70,
      currentIndex: secciones.indexOf(currentIndex),
      selectedFontSize: 12,
      unselectedFontSize: 12,
      items: [
        const BottomNavigationBarItem(
          icon: Icon(Icons.home_outlined),
          label: 'Inicio',
        ),
        const BottomNavigationBarItem(
          icon: Icon(Icons.calendar_today),
          label: 'Calendario',
        ),
        if (!esAdmin)
          const BottomNavigationBarItem(
            icon: Icon(Icons.description_outlined),
            label: 'Permisos',
          ),
        const BottomNavigationBarItem(
          icon: Icon(Icons.notifications_none),
          label: 'Avisos',
        ),
        const BottomNavigationBarItem(
          icon: Icon(Icons.badge_outlined),
          label: 'Perfil',
        ),
      ],
      onTap: (index) {
        final seccion = secciones[index];
        if (seccion != currentIndex) abrirSeccion(context, seccion);
      },
    );
  }
}
