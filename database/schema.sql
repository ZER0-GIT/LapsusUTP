-- El esquema se crea dentro de MYSQL_DATABASE por Docker Compose.
CREATE TABLE usuario (
  id_usuario BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  nombres VARCHAR(100) NOT NULL,
  apellidos VARCHAR(100) NOT NULL,
  correo VARCHAR(180) NOT NULL UNIQUE,
  contrasena_hash VARCHAR(255) NOT NULL,
  rol ENUM('ADMIN','OPERADOR','CLIENTE') NOT NULL,
  saldo DECIMAL(12,2) NOT NULL DEFAULT 0,
  activo BOOLEAN NOT NULL DEFAULT TRUE,
  creado_en DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CHECK (saldo >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE categoria_pc (
  id_categoria_pc BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(100) NOT NULL UNIQUE,
  tarifa_hora DECIMAL(10,2) NOT NULL,
  activa BOOLEAN NOT NULL DEFAULT TRUE,
  CHECK (tarifa_hora > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE computadora (
  id_computadora BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  id_categoria_pc BIGINT NOT NULL,
  codigo VARCHAR(50) NOT NULL UNIQUE,
  descripcion VARCHAR(255),
  habilitada BOOLEAN NOT NULL DEFAULT TRUE,
  FOREIGN KEY (id_categoria_pc) REFERENCES categoria_pc(id_categoria_pc)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE promocion (
  id_promocion BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(100) NOT NULL,
  recarga_minima DECIMAL(12,2) NOT NULL,
  bonificacion DECIMAL(12,2) NOT NULL,
  fecha_inicio DATETIME NOT NULL,
  fecha_fin DATETIME NOT NULL,
  activo BOOLEAN NOT NULL DEFAULT TRUE,
  CHECK (recarga_minima > 0 AND bonificacion >= 0),
  CHECK (fecha_fin > fecha_inicio)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE sesion (
  id_sesion BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  id_cliente BIGINT,
  rol_cliente VARCHAR(20) NOT NULL DEFAULT 'CLIENTE',
  id_computadora BIGINT NOT NULL,
  creada_por BIGINT NOT NULL,
  tipo ENUM('LIBRE','PROGRAMADA','CUENTA') NOT NULL,
  estado ENUM('ACTIVA','PAUSADA','FINALIZADA') NOT NULL,
  tarifa_hora_aplicada DECIMAL(10,2) NOT NULL,
  segundos_programados BIGINT,
  monto_programado DECIMAL(12,2),
  segundos_efectivos BIGINT NOT NULL DEFAULT 0,
  consumo_acumulado DECIMAL(18,6) NOT NULL DEFAULT 0,
  monto_cobrado DECIMAL(12,2) NOT NULL DEFAULT 0,
  iniciada_en DATETIME NOT NULL,
  inicio_tramo_en DATETIME,
  pausada_en DATETIME,
  pausada_por BIGINT,
  rol_personal_pausa VARCHAR(20),
  finalizada_en DATETIME,
  computadora_vigente BIGINT GENERATED ALWAYS AS (CASE WHEN estado IN ('ACTIVA','PAUSADA') THEN id_computadora ELSE NULL END) STORED,
  cliente_vigente BIGINT GENERATED ALWAYS AS (CASE WHEN estado IN ('ACTIVA','PAUSADA') THEN id_cliente ELSE NULL END) STORED,
  UNIQUE KEY uq_sesion_computadora_vigente (computadora_vigente),
  UNIQUE KEY uq_sesion_cliente_vigente (cliente_vigente),
  INDEX idx_sesion_inicio (iniciada_en),
  FOREIGN KEY (id_cliente) REFERENCES usuario(id_usuario),
  FOREIGN KEY (id_computadora) REFERENCES computadora(id_computadora),
  FOREIGN KEY (creada_por) REFERENCES usuario(id_usuario),
  FOREIGN KEY (pausada_por) REFERENCES usuario(id_usuario),
  CHECK (tarifa_hora_aplicada > 0 AND segundos_efectivos >= 0 AND consumo_acumulado >= 0 AND monto_cobrado >= 0),
  CHECK (tipo <> 'CUENTA' OR id_cliente IS NOT NULL),
  CHECK ((tipo = 'PROGRAMADA' AND segundos_programados > 0 AND monto_programado > 0) OR (tipo <> 'PROGRAMADA' AND segundos_programados IS NULL AND monto_programado IS NULL)),
  CHECK ((estado = 'FINALIZADA' AND finalizada_en IS NOT NULL) OR (estado <> 'FINALIZADA' AND finalizada_en IS NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE pago (
  id_pago BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  id_sesion BIGINT,
  id_usuario BIGINT,
  id_promocion BIGINT,
  tipo ENUM('SESION','RECARGA') NOT NULL,
  monto DECIMAL(12,2) NOT NULL,
  bonificacion DECIMAL(12,2) NOT NULL DEFAULT 0,
  metodo ENUM('EFECTIVO','TRANSFERENCIA','BILLETERA') NOT NULL,
  fecha_pago DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (id_sesion) REFERENCES sesion(id_sesion),
  FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario),
  FOREIGN KEY (id_promocion) REFERENCES promocion(id_promocion),
  INDEX idx_pago_fecha (fecha_pago),
  CHECK (monto > 0 AND bonificacion >= 0),
  CHECK ((tipo = 'RECARGA' AND id_usuario IS NOT NULL AND id_sesion IS NULL AND metodo <> 'BILLETERA') OR (tipo = 'SESION' AND id_sesion IS NOT NULL AND id_promocion IS NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE movimiento_saldo (
  id_movimiento BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  id_usuario BIGINT NOT NULL,
  id_sesion BIGINT,
  id_pago BIGINT,
  tipo ENUM('RECARGA','BONIFICACION','CONSUMO') NOT NULL,
  monto DECIMAL(12,2) NOT NULL,
  fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario),
  FOREIGN KEY (id_sesion) REFERENCES sesion(id_sesion),
  FOREIGN KEY (id_pago) REFERENCES pago(id_pago),
  CHECK (monto > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE transferencia (
  id_transferencia BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  id_sesion BIGINT NOT NULL,
  id_origen BIGINT NOT NULL,
  id_destino BIGINT NOT NULL,
  id_operador BIGINT NOT NULL,
  fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (id_sesion) REFERENCES sesion(id_sesion),
  FOREIGN KEY (id_origen) REFERENCES computadora(id_computadora),
  FOREIGN KEY (id_destino) REFERENCES computadora(id_computadora),
  FOREIGN KEY (id_operador) REFERENCES usuario(id_usuario),
  CHECK (id_origen <> id_destino)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE notificacion (
  id_notificacion BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  id_usuario BIGINT,
  id_sesion BIGINT,
  tipo ENUM('SOLICITUD_TIEMPO','AVISO','SISTEMA') NOT NULL,
  mensaje VARCHAR(255) NOT NULL,
  estado ENUM('PENDIENTE','ATENDIDA','RECHAZADA') NOT NULL DEFAULT 'PENDIENTE',
  leida BOOLEAN NOT NULL DEFAULT FALSE,
  fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario),
  FOREIGN KEY (id_sesion) REFERENCES sesion(id_sesion)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
