/*
 * Copyright (C) 2015 - The CanZE Team (http://canze.fisch.lu)
 * Copyright (C) 2024 - Martino Michele
 *
 * Modified by Michele (2024):
 * - Modifiche per veicoli Spring Model Year 24 (Phase2)
 * - Scrittura del gestore di scrittura log e test files
 * - Riscrittura test OBD e Migliorato lettura dati per OBD di fascia media
 * - Modifica campi da poter monitorare (tutti i presenti nell'asset)
 * - Molte altre piccole migliorie come icone colorate etc.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses/>.
 */

package mike.canze.classes;

public class Sid {
    public static final String ACPilot                              = "800.610d.24";  // Virtual field
    public static final String ACPilotAmps                          = "42e.38";
    public static final String ACPilotDutyCycle                     = "793.625026.24";
    public static final String ACSPilotDutyCycle                    = "776.625026.24";
    public static final String Aux12A                               = "1fd.0";
    public static final String Aux12V                               = "7ec.622005.24";  
    public static final String AuxStatus                            = "638.37";
    public static final String AvailableChargingPower               = "427.40"; 
    public static final String AvailableEnergy                      = "427.49";
    public static final String AvailableThermalComfortPower         = "7ec.6234c8.24";
    public static final String AverageBatteryTemperature            = "7bb.6104.600";   
    public static final String AverageConsumption                   = "654.52";
    public static final String BatteryConditioningMode              = "432.36";
    public static final String BatterySerial                        = "7bb.6163.16";
    public static final String BCBInternalTemp                      = "7ec.62310a.24";
    public static final String BcbTesterAwake                       = "793.7e01.0";
    public static final String BcbTesterInit                        = "793.50c0.0";
    public static final String BcbVersion                           = "793.6180.144";
    public static final String BCBWaterTemp                         = "7ec.623109.25";
    public static final String BestAverageConsumption               = "62d.10";
    public static final String CCSCPLCComStatus                     = "7c8.62033a.28";
    public static final String CCSEVReady                           = "7c8.620329.31";
    public static final String CCSEVRequestState                    = "7c8.620326.28";
    public static final String CCSEVSECurrentLimitReached           = "7c8.62032d.31";
    public static final String CCSEVSEMaxCurrent                    = "7c8.62300a.24";
    public static final String CCSEVSEMaxPower                      = "7c8.623006.24";
    public static final String CCSEVSEMaxVoltage                    = "7c8.623008.24";
    public static final String CCSEVSEPowerLimitReached             = "7c8.620334.31";
    public static final String CCSEVSEPresentCurrent                = "7c8.620335.24";
    public static final String CCSEVSEPresentVoltage                = "7c8.620336.24";
    public static final String CCSEVSEState                         = "7c8.62032c.28";
    public static final String CCSEVSEStatus                        = "7c8.62033c.24";
    public static final String CCSEVSEVoltageLimitReaced            = "7c8.620337.31";
    public static final String CCSFailureStatus                     = "7c8.62033b.24";
    public static final String ChargingPower                        = "42e.56";
    public static final String ChargingStatusDisplay                = "65b.41";
	public static final String ClimACCompressorAuth                 = "7ec.623435.30";
    public static final String ClimACCompressorError                = "7ec.623439.30";
    public static final String ClimACCompressorInterlock            = "7ec.623377.30";
    public static final String ClimACCompressorRPM                  = "7ec.623436.24";
    public static final String ClimACCompressorState                = "7ec.62343b.30";
    public static final String ClimACCompressorTemp                 = "7ec.623438.24";
    public static final String ClimACCompressorVoltage              = "7ec.623437.24";
    public static final String ClimACConsumption                    = "7ec.6233a7.24";    
    public static final String ClimBlowerSpeed                      = "7ec.6233a4.24";
    public static final String ClimaLoopMode                        = "42a.48";
    public static final String Coasting_Torque                      = "18a.27";
    public static final String CompletionStatus                     = "793.625064.24";
    public static final String Consumption                          = "800.6102.24";  // Virtual field
    public static final String Counter_Full                         = "7bb.6166.48";
    public static final String Counter_Partial                      = "7bb.6166.64";
    public static final String CurrentUnderLoad                     = "7ec.623484.24";
    public static final String CumulatedEnergy                      = "7bb.629245.24";
    public static final String DcLoad                               = "7ec.623028.24";
    public static final String DcPowerIn                            = "800.6103.24"; 	// Virtual field
    public static final String DcPowerOut                           = "800.6109.24"; 	// Virtual field
    public static final String DriverBrakeWheel_Torque_Request      = "130.44"; 
    public static final String ElecBrakeTorque                      = "800.610a.24"; 	// Virtual field
    public static final String ElecBrakeWheelsTorqueApplied         = "1f8.28"; 
    public static final String EngineFanSpeed                       = "42e.20";
    public static final String EngineFanSpeedCounter                = "7ec.6233f7.24";
    public static final String ETSState                             = "7ec.62332b.29";
    public static final String EVC                                  = "7ec.5003.0"; 
    public static final String EVC_Odometer                         = "7ec.622006.24";
    public static final String ExternalTemp                         = "763.62200c.24";
    public static final String FanActivation                        = "7ec.6233a8.24";
    public static final String FanCabinStatus                       = "7ec.62332a.31";
    public static final String FreonPressure                        = "7ec.623376.24";
    public static final String FrictionTorque                       = "800.6101.24"; 	// Virtual field
    public static final String GPSLocation                          = "800.610e.24"; 	// Virtual field
    public static final String GroundResistance                     = "793.625062.24";
    public static final String HeaterSetpoint                       = "699.8";
    public static final String HeatWaterTemp                        = "7ec.623307.24";
    public static final String HvCoolingState                       = "430.38";
    public static final String HvEvaporationTemp                    = "430.40";
    public static final String HvKilometers                         = "7bb.6161.96";
    public static final String HVSoC                                = "7ec.622002.24";
    public static final String HvTemp                               = "42e.44";
    public static final String HydraulicTorqueRequest               = "7bc.624b7d.28";  
    public static final String Instant_Consumption                  = "800.6100.24"; 	// Virtual field
    public static final String InterPhaseVoltage12                  = "793.62503f.24";  
    public static final String InterPhaseVoltage23                  = "793.625041.24";
    public static final String InterPhaseVoltage31                  = "793.625042.24";
    public static final String MainsActivePower                     = "793.62504a.24";
    public static final String MainsCurrentType                     = "793.625017.29";
    public static final String MaxCharge                            = "7bb.6101.336";
    public static final String MeanEffectiveTorque                  = "186.16";
    public static final String OH_ClimTempDisplay                   = "764.6145.29";
    public static final String OHS_ClimTempDisplay                  = "7ec.62352e.24";
    public static final String PEBTorque                            = "77e.623025.24";
    public static final String Pedal                                = "186.40"; 
    public static final String Phase1currentRMS                     = "793.622001.24";
    public static final String Phase2CurrentRMS                     = "793.62503a.24"; 
    public static final String Phase3CurrentRMS                     = "793.62503b.24";
    public static final String PhaseVoltage1                        = "793.62502c.24"; 
    public static final String PhaseVoltage2                        = "793.62502d.24";
    public static final String PhaseVoltage3                        = "793.62502e.24";
    public static final String PlugConnected                        = "654.2";
    public static final String Preamble_BalancingBytes              = "7bb.6107.";
    public static final String Preamble_CellVoltages1               = "7bb.6141."; 
    public static final String Preamble_CellVoltages2               = "7bb.6142."; 
    public static final String Preamble_CompartmentTemperatures     = "7bb.6104."; 
    public static final String Preamble_DUR                         = "7ec.6233d9."; 
    public static final String Preamble_END                         = "7ec.6233d5."; 
    public static final String Preamble_KM                          = "7ec.6233d4."; 
    public static final String Preamble_SOC                         = "7ec.6233d7."; 
    public static final String Preamble_TMP                         = "7ec.6233d8."; 
    public static final String Preamble_TYP                         = "7ec.6233d6."; 
    public static final String Pressure                             = "764.6143.134";
    public static final String PtcRelay1                            = "7ec.623498.31";
    public static final String PtcRelay2                            = "7ec.62349a.31";
    public static final String PtcRelay3                            = "7ec.62349c.31";
    public static final String RangeEstimate                        = "654.42";
    public static final String RealOdometer                         = "763.62f0d0.24";
    public static final String RealSoC                              = "7bb.6103.192";    
    public static final String RealSpeed                            = "5d7.0";
    public static final String RangeCalcolated                      = "800.610f.24"; 	// Virtual field
    public static final String SoC                                  = "42e.0";  
    public static final String SOH                                  = "7ec.623206.24";
    public static final String SOHAvg                               = "658.33";
    public static final String SpringThermalComfortPower            = "7ec.6234cf.24";
    public static final String SupervisorState                      = "793.625063.24";
    public static final String ThermalComfortPower                  = "764.6143.88";
    public static final String TireFLPressure                       = "673.40";
    public static final String TireFLState                          = "673.11";
    public static final String TireFRPressure                       = "673.32";
    public static final String TireFRState                          = "673.8";
    public static final String TireRLPressure                       = "673.24";
    public static final String TireRLState                          = "673.5";
    public static final String TireRRPressure                       = "673.16";
    public static final String TireRRState                          = "673.2";
    public static final String TireSpdPresMisadaption               = "673.0";
    public static final String TorqueRequest                        = "7ec.622243.24";
    public static final String Total_kWh                            = "7bb.6161.120";
    public static final String Total_km                             = "7bb.6161.96";
    public static final String TotalNegativeTorque                  = "800.610c.24"; 	// Virtual field
    public static final String TotalPositiveTorque                  = "800.610b.24"; 	// Virtual field
    public static final String TotalPotentialResistiveWheelsTorque  = "1f8.16"; 
    public static final String Total_Regen_kWh		                = "7bb.629247.24";
    public static final String TpmsState                            = "765.6171.16";
    public static final String TractionBatteryCurrent               = "7ec.623204.24";
    public static final String TractionBatteryVoltage               = "7ec.623203.24";
    public static final String TripConsumptionB                     = "7ec.6233dc.24";
    public static final String TripDistanceB                        = "763.622101.24";
    public static final String TripEnergyB                          = "7ec.6233dd.24";
    public static final String TripMeterB                           = "7ec.6233de.24";
    public static final String TripTimerB                           = "763.622104.24";
    public static final String UserSoC                              = "42e.0";
    public static final String VehicleSerial                        = "7bb.6162.16";
    public static final String VehicleState                         = "35c.5";
    public static final String VoltageUnderLoad                     = "7ec.623485.24"; 
    public static final String WorstAverageConsumption              = "62d.0";
}
