import { ApiProperty } from '@nestjs/swagger';

export class RoleDto {
  @ApiProperty()
  id!: number;

  @ApiProperty()
  code!: string;

  @ApiProperty()
  libelle!: string;
}

export class UtilisateurDto {
  @ApiProperty()
  id!: number;

  @ApiProperty()
  keycloakId!: string;

  @ApiProperty()
  nom!: string;

  @ApiProperty()
  prenom!: string;

  @ApiProperty()
  email!: string;

  @ApiProperty()
  statut!: string;

  @ApiProperty({ type: [RoleDto] })
  roles!: RoleDto[];
}
