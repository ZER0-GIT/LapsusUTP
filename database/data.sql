-- Cuentas ficticias: contraseña de demostración LapsusDemo2026!
INSERT INTO usuario (nombres, apellidos, correo, contrasena_hash, rol, saldo) VALUES
('Admin', 'Demo', 'admin@ejemplo.utp', 'pbkdf2-sha256$600000$jS4rHSQ2wKKr4YPXepLp8w==$/MwKF5v76GjGjeVWw84cON7qTanpuP5ZxdyIgi6fei0=', 'ADMIN', 0),
('Operador', 'Demo', 'operador@ejemplo.utp', 'pbkdf2-sha256$600000$sQdfVNZut1hK8Pf1s/qLog==$0RkjEjW2TG+vlstdaZ13Qrb8viD8VH+Bf0N6BbC+OfI=', 'OPERADOR', 0),
('Ana', 'Demo', 'ana@ejemplo.utp', 'pbkdf2-sha256$600000$yXSwslQ2DOfFLrdKF7QALw==$aCXAujfQQjN2r8LtuhXFAa6jDQ3KuDzUkv7AO1NK1xY=', 'CLIENTE', 0),
('Luis', 'Demo', 'luis@ejemplo.utp', 'pbkdf2-sha256$600000$zyzLJigo4++kF7RTM2dTQQ==$jaXMv9tVjAiYftaBcsqQDM3n7eay3oIwrX//fAAzPSg=', 'CLIENTE', 0);

INSERT INTO categoria_pc (nombre, tarifa_hora) VALUES ('Normal', 3.00), ('VIP', 4.00), ('Premium', 6.00);
INSERT INTO computadora (id_categoria_pc, codigo, descripcion) VALUES
(1, 'PC-001', 'Normal 01'), (1, 'PC-002', 'Normal 02'), (2, 'PC-003', 'VIP 01'), (3, 'PC-004', 'Premium 01');
INSERT INTO promocion (nombre, recarga_minima, bonificacion, fecha_inicio, fecha_fin)
VALUES ('Recarga 10 y recibe 12', 10.00, 2.00, '2026-01-01 00:00:00', '2030-01-01 00:00:00');
