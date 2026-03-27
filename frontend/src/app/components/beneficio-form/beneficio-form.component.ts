import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { BeneficioService } from '../../services/beneficio.service';

@Component({
  selector: 'app-beneficio-form',
  templateUrl: './beneficio-form.component.html'
})
export class BeneficioFormComponent implements OnInit {

  form!: FormGroup;
  editando = false;
  beneficioId?: number;
  erro = '';
  salvando = false;
  carregando = false;

  constructor(
    private fb: FormBuilder,
    private service: BeneficioService,
    private route: ActivatedRoute,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.form = this.fb.group({
      nome: ['', [Validators.required, Validators.maxLength(100)]],
      descricao: ['', [Validators.maxLength(255)]],
      valor: [0, [Validators.required, Validators.min(0)]],
      ativo: [true]
    });

    const id = this.route.snapshot.params['id'];
    if (id) {
      this.editando = true;
      this.beneficioId = +id;
      this.carregando = true;
      this.service.buscar(this.beneficioId).subscribe({
        next: (b) => {
          this.form.patchValue({
            nome: b.nome,
            descricao: b.descricao,
            valor: b.valor,
            ativo: b.ativo
          });
          this.carregando = false;
        },
        error: () => {
          this.erro = 'Erro ao carregar beneficio';
          this.carregando = false;
        }
      });
    }
  }

  salvar(): void {
    if (this.form.invalid || this.salvando) return;

    this.salvando = true;
    this.erro = '';
    const dados = this.form.value;

    if (this.editando && this.beneficioId) {
      this.service.atualizar(this.beneficioId, dados).subscribe({
        next: () => this.router.navigate(['/beneficios']),
        error: (err) => {
          this.erro = err.error?.error || 'Erro ao atualizar';
          this.salvando = false;
        }
      });
    } else {
      this.service.criar(dados).subscribe({
        next: () => this.router.navigate(['/beneficios']),
        error: (err) => {
          this.erro = err.error?.error || 'Erro ao criar';
          this.salvando = false;
        }
      });
    }
  }

  cancelar(): void {
    this.router.navigate(['/beneficios']);
  }
}
