import { Component, OnInit } from '@angular/core';
import { BeneficioService } from '../../services/beneficio.service';
import { TransferenciaResponse } from '../../models/beneficio.model';

@Component({
  selector: 'app-transferencia-historico',
  templateUrl: './transferencia-historico.component.html'
})
export class TransferenciaHistoricoComponent implements OnInit {

  transferencias: TransferenciaResponse[] = [];
  loading = false;
  erro = '';

  constructor(private service: BeneficioService) {}

  ngOnInit(): void {
    this.carregar();
  }

  carregar(): void {
    this.loading = true;
    this.service.listarTransferencias().subscribe({
      next: (data) => {
        this.transferencias = data;
        this.loading = false;
      },
      error: () => {
        this.erro = 'Erro ao carregar historico de transferencias';
        this.loading = false;
      }
    });
  }
}
