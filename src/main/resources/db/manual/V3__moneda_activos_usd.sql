-- El costo de los activos registrados en otra moneda ya se guardó convertido a USD,
-- pero conservaron el código de la moneda original. Esto corrige solo el código.
--
-- Revise primero la lista: si algún activo se EDITÓ con un costo en otra moneda, ese costo
-- no se convirtió; corríjalo desde la aplicación antes de ejecutar el UPDATE.
SELECT id, codigo_inventario, nombre, costo_adquisicion, moneda
FROM activos
WHERE moneda <> 'USD';

-- UPDATE activos SET moneda = 'USD' WHERE moneda <> 'USD';
