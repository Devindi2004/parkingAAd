package com.parksmart.service.impl;

import com.parksmart.dto.AppointmentRequest;
import com.parksmart.entity.Appointment;
import com.parksmart.entity.AppointmentStatus;
import com.parksmart.entity.Transaction;
import com.parksmart.repository.AppointmentRepository;
import com.parksmart.repository.ParkingSlotRepository;
import com.parksmart.repository.TransactionRepository;
import com.parksmart.repository.UserRepository;
import com.parksmart.repository.VehicleRepository;
import com.parksmart.service.AppointmentService;
import com.parksmart.service.PaymentService;
import com.parksmart.util.QrCodeUtil;
import org.springframework.stereotype.Service;

@Service
public class AppointmentServiceImpl implements AppointmentService {
  private final AppointmentRepository appointmentRepository;
  private final UserRepository userRepository;
  private final VehicleRepository vehicleRepository;
  private final ParkingSlotRepository parkingSlotRepository;
  private final TransactionRepository transactionRepository;
  private final QrCodeUtil qrCodeUtil;
  private final PaymentService paymentService;

  public AppointmentServiceImpl(AppointmentRepository appointmentRepository,
                                UserRepository userRepository,
                                VehicleRepository vehicleRepository,
                                ParkingSlotRepository parkingSlotRepository,
                                TransactionRepository transactionRepository,
                                QrCodeUtil qrCodeUtil,
                                PaymentService paymentService) {
    this.appointmentRepository = appointmentRepository;
    this.userRepository = userRepository;
    this.vehicleRepository = vehicleRepository;
    this.parkingSlotRepository = parkingSlotRepository;
    this.transactionRepository = transactionRepository;
    this.qrCodeUtil = qrCodeUtil;
    this.paymentService = paymentService;
  }

  @Override
  public Appointment request(AppointmentRequest request) {
    Appointment appt = new Appointment();
    appt.setUser(userRepository.findById(request.getUserId()).orElseThrow());
    appt.setVehicle(vehicleRepository.findById(request.getVehicleId()).orElseThrow());
    appt.setSlot(parkingSlotRepository.findById(request.getSlotId()).orElseThrow());
    appt.setStartTime(request.getStartTime());
    appt.setEndTime(request.getEndTime());
    appt.setStatus(AppointmentStatus.PENDING);
    return appointmentRepository.save(appt);
  }

  @Override
  public Appointment approve(Long appointmentId, double totalAmount) {
    Appointment appt = appointmentRepository.findById(appointmentId).orElseThrow();
    appt.setStatus(AppointmentStatus.CONFIRMED);

    String qrPayload = "APPT-" + appt.getId() + "-USER-" + appt.getUser().getId();
    appt.setQrData(qrCodeUtil.generateQrBase64(qrPayload));

    Transaction tx = new Transaction();
    tx.setAppointment(appt);
    tx.setTotalAmount(totalAmount);
    tx.setAgentShare(paymentService.agentShare(totalAmount));
    tx.setOwnerShare(paymentService.ownerShare(totalAmount));
    transactionRepository.save(tx);

    return appointmentRepository.save(appt);
  }

  @Override
  public Appointment reject(Long appointmentId) {
    Appointment appt = appointmentRepository.findById(appointmentId).orElseThrow();
    appt.setStatus(AppointmentStatus.REJECTED);
    return appointmentRepository.save(appt);
  }
}
