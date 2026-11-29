class Fichaje {
  final int id;
  final DateTime entrada;
  final DateTime? salida;

  Fichaje({required this.id, required this.entrada, this.salida});

  factory Fichaje.fromJson(Map<String, dynamic> json) {
    return Fichaje(
      id: json['idFichaje'],
      entrada: DateTime.parse(json['entrada']),
      salida: json['salida'] == null ? null : DateTime.parse(json['salida']),
    );
  }
}
