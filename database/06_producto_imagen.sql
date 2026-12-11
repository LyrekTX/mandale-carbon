/* Añade soporte de imagen opcional a productos existentes. */
USE bd_mandale_carbon;
GO

IF COL_LENGTH('dbo.producto','imagen_url') IS NULL
    ALTER TABLE dbo.producto ADD imagen_url VARCHAR(255) NULL;
GO
