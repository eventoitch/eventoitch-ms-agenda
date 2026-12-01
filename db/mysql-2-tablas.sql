-- Tablas de ms-agenda (MySQL / MariaDB / TiDB). Ejecutar despues de mysql-1-usuario.sql.
-- Generado de las entidades.
USE agendaITCH;

CREATE TABLE `agenda` (
  `idAgenda` bigint(20) NOT NULL AUTO_INCREMENT,
  `espacioId` bigint(20) NOT NULL,
  `estadoDisponibilidad` enum('DISPONIBLE','OCUPADO') NOT NULL,
  `estatus` int(11) NOT NULL,
  `eventoId` bigint(20) NOT NULL,
  `fechaFin` date NOT NULL,
  `fechaInicio` date NOT NULL,
  `horaFin` time NOT NULL,
  `horaInicio` time NOT NULL,
  `nombreEspacio` varchar(255) DEFAULT NULL,
  `tituloEvento` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`idAgenda`)
) DEFAULT CHARSET=utf8mb4;
CREATE TABLE `bloqueo_espacio` (
  `espacioId` bigint(20) NOT NULL,
  PRIMARY KEY (`espacioId`)
) DEFAULT CHARSET=utf8mb4;
