import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { BeneficioService } from '../../services/beneficio.service';
import { Beneficio } from '../../models/beneficio.model';

@Component({
  selector: 'app-transferencia',
  templateUrl: './transferencia.component.html'
})
export class TransferenciaComponent implements OnInit {

  form!: FormGroup;
  beneficios: Beneficio[] = [];
  mensagem = '';
  erro = '';
  loading = false;
  transferindo = false;

  constructor(
    private fb: FormBuilder,
    private service: BeneficioService,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.form = this.fb.group({
      origemId: [null, Validators.required],
      destinoId: [null, Validators.required],
      valor: [null, [Validators.required, Validators.min(0.01)]],
      observacao: ['', Validators.maxLength(255)]
    });

    this.carregarBeneficios();
  }

  carregarBeneficios(): void {
    this.loading = true;
    this.service.listar().subscribe({
      next: (data) => {
        this.beneficios = data;
        this.loading = false;
      },
      error: () => {
        this.erro = 'Erro ao carregar beneficios';
        this.loading = false;
      }
    });
  }

  transferir(): void {
    if (this.form.invalid || this.transferindo) return;

    const dados = this.form.value;

    if (dados.origemId === dados.destinoId) {
      this.erro = 'Origem e destino devem ser diferentes';
      return;
    }

    this.transferindo = true;
    this.erro = '';
    this.mensagem = '';

    const request = {
      origemId: dados.origemId,
      destinoId: dados.destinoId,
      valor: dados.valor,
      observacao: dados.observacao || null
    };

    this.service.transferir(request).subscribe({
      next: () => {
        this.mensagem = 'Transferencia realizada com sucesso!';
        this.erro = '';
        this.transferindo = false;
        this.form.reset();
        this.carregarBeneficios();
        this.autoDismiss();
      },
      error: (err) => {
        this.erro = err.error?.error || 'Erro ao realizar transferencia';
        this.mensagem = '';
        this.transferindo = false;
      }
    });
  }

  voltar(): void {
    this.router.navigate(['/beneficios']);
  }

  private autoDismiss(): void {
    setTimeout(() => { this.mensagem = ''; }, 5000);
  }
}
