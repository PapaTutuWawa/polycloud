package me.polynom.polycloud.testplugins.notes

import jakarta.persistence.Entity
import jakarta.persistence.Id
import me.polynom.polycloud.plugin.app.PolycloudPlugin
import org.springframework.data.repository.CrudRepository
import org.springframework.stereotype.Component
import java.util.UUID

@Entity
class Note(
    @Id
    val id: UUID,
    val text: String,
    val author: String?,
)

interface NoteRepository : CrudRepository<Note, UUID>

@Component
class NotesService(
    private val repository: NoteRepository,
) : PolycloudPlugin {
    fun add(text: String) {
        repository.save(Note(UUID.randomUUID(), text, null))
    }

    fun count() = repository.count()

    override fun register() = Unit
}
