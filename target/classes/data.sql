-- Datos de ejemplo (los mismos del proyecto JDBC). Las TABLAS ya no se crean aqui:
-- las genera Hibernate a partir de las clases @Entity. Se nombran las columnas porque
-- el orden en que Hibernate crea las columnas no tiene por que coincidir con el original.

INSERT INTO editorial (id_editorial, nombre, correo_contacto) VALUES ('E-001', 'Editorial Gaceta',  'contacto@gaceta.com');
INSERT INTO editorial (id_editorial, nombre, correo_contacto) VALUES ('E-002', 'Letras Libres',     'contacto@letraslibres.com');
INSERT INTO editorial (id_editorial, nombre, correo_contacto) VALUES ('E-003', 'Fondo Peninsular',  'ventas@fondopeninsular.com');

INSERT INTO stand (id_stand, dimensiones, metros_cuadrados, precio, estado) VALUES ('S-01', '3x3', 9.0,  4500.0,  'RESERVADO');
INSERT INTO stand (id_stand, dimensiones, metros_cuadrados, precio, estado) VALUES ('S-02', '4x4', 16.0, 8000.0,  'OCUPADO');
INSERT INTO stand (id_stand, dimensiones, metros_cuadrados, precio, estado) VALUES ('S-03', '3x3', 9.0,  4500.0,  'DISPONIBLE');
INSERT INTO stand (id_stand, dimensiones, metros_cuadrados, precio, estado) VALUES ('S-04', '4x5', 20.0, 10000.0, 'BLOQUEADO');
INSERT INTO stand (id_stand, dimensiones, metros_cuadrados, precio, estado) VALUES ('S-05', '3x4', 12.0, 6000.0,  'RESERVADO');

INSERT INTO reservacion (id_reservacion, id_stand, id_editorial, fecha_reservacion, vigencia_reserva, costo_total, fecha_limite_pago)
    VALUES (1, 'S-01', 'E-001', CURRENT_DATE, DATEADD('DAY', 1, CURRENT_DATE), 4500.0, DATEADD('DAY', 2, CURRENT_DATE));
INSERT INTO reservacion (id_reservacion, id_stand, id_editorial, fecha_reservacion, vigencia_reserva, costo_total, fecha_limite_pago)
    VALUES (2, 'S-02', 'E-002', DATEADD('DAY', -10, CURRENT_DATE), NULL, 8000.0, DATEADD('DAY', 20, CURRENT_DATE));
INSERT INTO reservacion (id_reservacion, id_stand, id_editorial, fecha_reservacion, vigencia_reserva, costo_total, fecha_limite_pago)
    VALUES (3, 'S-05', 'E-003', CURRENT_DATE, DATEADD('DAY', 10, CURRENT_DATE), 6000.0, DATEADD('DAY', 30, CURRENT_DATE));

-- La reservacion 2 lleva 4800 de 8000 (60%)
INSERT INTO pago (id_pago, id_reservacion, fecha_pago, monto) VALUES (1, 2, DATEADD('DAY', -10, CURRENT_DATE), 3000.0);
INSERT INTO pago (id_pago, id_reservacion, fecha_pago, monto) VALUES (2, 2, DATEADD('DAY', -3, CURRENT_DATE),  1800.0);
INSERT INTO pago (id_pago, id_reservacion, fecha_pago, monto) VALUES (3, 3, CURRENT_DATE, 1000.0);
