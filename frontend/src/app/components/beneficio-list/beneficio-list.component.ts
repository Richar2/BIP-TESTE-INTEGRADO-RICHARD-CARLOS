import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { BeneficioService } from '../../services/beneficio.service';
import { Beneficio } from '../../models/beneficio.model';

@Component({
  selector: 'app-beneficio-list',
  templateUrl: './beneficio-list.component.html'
})
export class BeneficioListComponent implements OnInit {

  beneficios: Beneficio[] = [];
  mensagem = '';
  erro = '';
  loading = false;

  constructor(
    private service: BeneficioService,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.carregar();
  }

  carregar(): void {
    this.loading = true;
    this.erro = '';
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

  editar(id: number): void {
    this.router.navigate(['/beneficios/editar', id]);
  }

  deletar(id: number): void {
    if (confirm('Deseja desativar este beneficio?')) {
      this.loading = true;
      this.service.deletar(id).subscribe({
        next: () => {
          this.mensagem = 'Beneficio desativado com sucesso';
          this.erro = '';
          this.carregar();
          setTimeout(() => { this.mensagem = ''; }, 5000);
        },
        error: (err) => {
          this.erro = err.error?.error || 'Erro ao desativar beneficio';
          this.loading = false;
        }
      });
    }
  }
}
