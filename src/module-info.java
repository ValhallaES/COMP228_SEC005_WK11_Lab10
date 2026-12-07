module Wk11_Lab10 {
	requires javafx.controls;
	requires java.sql;
	opens ca.campusbank.atm to javafx.graphics;
	opens ca.campusbank.atm.model to javafx.base;
}
